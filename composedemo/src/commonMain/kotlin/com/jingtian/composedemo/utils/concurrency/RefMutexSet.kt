package com.jingtian.composedemo.utils.concurrency

import androidx.annotation.IntRange
import androidx.collection.mutableObjectIntMapOf
import kotlinx.atomicfu.atomicArrayOfNulls
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.atomicfu.locks.withLock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.yield
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

class ArcObjWrapper<V>(val value: V, initialRefCount: Int = 0) {
    var refCount: Int = initialRefCount
}

class MutablePair<A, B>(var first: A, var second: B)

class ResourcePool<K: Any, V>(
    @IntRange(from = 1)
    val capacity: Int,
    val creator: (K) -> V,
    val onRelease: (K, V) -> Unit,
) {
    val allocateMap = mutableMapOf<K, ArcObjWrapper<MutablePair<Mutex, V>>>()
    val lock = Mutex()
    val semaphore = Semaphore(permits = capacity)
    val waitingMap = mutableMapOf<K, Mutex>()

    @OptIn(ExperimentalContracts::class)
    suspend inline fun <T> withPermit(key: K, block: (V) -> Pair<T, V>): T {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        val existingRes = lock.withLock {
            val existingRes = allocateMap[key]
            existingRes?.refCount?.inc()
            existingRes
        }

        if (existingRes != null) {
            return useResource(existingRes, key, block)
        }

        val waitingLock = lock.withLock {
            waitingMap[key] ?: Mutex().also { waitingMap[key] = it }
        }

        val newResource = waitingLock.withLock {
            val doubleCheckRes = allocateMap[key]
            if (doubleCheckRes != null) {
                doubleCheckRes
            } else {
                semaphore.acquire()
                try {
                    val newResource = allocateMap[key] ?: ArcObjWrapper(MutablePair(Mutex(), creator(key)), initialRefCount = 1)
                    allocateMap[key] = newResource
                    newResource
                } catch (e: Throwable) {
                    semaphore.release()
                    throw e
                }
            }
        }

        return useResource(newResource, key, block)
    }

    @OptIn(ExperimentalContracts::class)
    suspend inline fun <T> useResource(resource: ArcObjWrapper<MutablePair<Mutex, V>>, key: K, block: (V) -> Pair<T, V>) : T {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        return try {
            resource.value.first.withLock {
                val (ret, next) = block(resource.value.second)
                resource.value.second = next
                ret
            }
        } finally {
            lock.withLock {
                if (--resource.refCount == 0) {
                    allocateMap.remove(key)
                    semaphore.release()
                    waitingMap.remove(key)
                    onRelease(key, resource.value.second)
                }
            }
        }
    }
}

class RefMutexMap<K: Any, V>(capacity: Int = 8) {
    val lockMap = ConcurrentHashMap<K, ArcObjWrapper<MutablePair<Mutex, V>>>(capacity)

    @OptIn(ExperimentalContracts::class)
    suspend inline fun <T> withPermit(key: K, crossinline creator: (K) -> V, block: (V) -> Pair<T, V>): T {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        val lock = lockMap.getOrPut(key) { cur ->
            (cur ?: ArcObjWrapper(MutablePair(Mutex(), creator(key)))).also { it.refCount++ }
        }
        return try {
            lock.value.first.withLock(action = {
                val (ret, next) = block(lock.value.second)
                lock.value.second = next
                ret
            })
        } finally {
            lockMap.getOrCompute(key) { current->
                current?.also {
                    it.refCount--
                }?.takeIf { it.refCount > 0 }
            }
        }
    }
}

class RefMutexSet<K: Any>(capacity: Int = 8) {

    val lockMap = ConcurrentHashMap<K, ArcObjWrapper<Mutex>>(capacity)

    @OptIn(ExperimentalContracts::class)
    suspend inline fun <T> withPermit(key: K, block: () -> T): T {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        val lock = lockMap.getOrPut(key) { cur ->
            (cur ?: ArcObjWrapper(Mutex())).also { it.refCount++ }
        }
        return try {
            lock.value.withLock(action = block)
        } finally {
            lockMap.getOrCompute(key) { current->
                current?.also {
                    it.refCount--
                }?.takeIf { it.refCount > 0 }
            }
        }
    }

    @OptIn(ExperimentalContracts::class)
    suspend inline fun <T> tryWithPermit(key: K, block: () -> T): T? {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        val lock = lockMap.getOrPut(key) { cur ->
            (cur ?: ArcObjWrapper<Mutex>(Mutex())).also { it.refCount++ }
        }
        return try {
            if (lock.value.tryLock()) {
                try {
                    block()
                } finally {
                    lock.value.unlock()
                }
            } else {
                null
            }
        } finally {
            lockMap.getOrCompute(key) { current->
                current?.also {
                    it.refCount--
                }?.takeIf { it.refCount > 0 }
            }
        }
    }
}

class ConcurrentHashMap<K: Any, V>(@IntRange(1, 31) capacity: Int) {
    val size = 2 shl capacity
    val mask = size - 1
    var values = atomicArrayOfNulls<Node<K, V>?>(size)

    companion object {
        private const val MAX_CAS_RETRY_COUNT = 5
    }
    class Node<K, V> {
        val lock: Mutex = Mutex()
        val list = hashMapOf<K, V>()
    }

    private fun hash(k: K): Int {
        val h = k.hashCode()
        return (h xor (h ushr 16)) and mask
    }

    suspend fun getNode(k: K): Node<K, V> {
        val h = hash(k)
        return getNode(h)
    }

    suspend fun getNode(h: Int): Node<K, V> {
        val slot = values[h]
        val node = slot.value
        if (node != null) {
            return node
        }
        val newNode = Node<K, V>()
        var retryCount = MAX_CAS_RETRY_COUNT
        while (true) {
            val node = slot.value
            if (node != null) {
                return node
            }
            if (slot.compareAndSet(null, newNode)) {
                return newNode
            }
            retryCount--
            if (retryCount > 0) {
                continue
            }
            retryCount = MAX_CAS_RETRY_COUNT
            yield()
        }
    }

    suspend fun get(k: K): V? {
        val node = getNode(k)
        return node.lock.withLock {
            node.list[k]
        }
    }

    suspend fun set(k: K, v: V) {
        val node = getNode(k)
        node.lock.withLock {
            node.list[k] = v
        }
    }

    suspend inline fun getOrPut(k: K, value: (V?) -> V): V {
        val node = getNode(k)
        return node.lock.withLock {
            value(node.list[k]).also {
                node.list[k] = it
            }
        }
    }

    suspend fun getOrCompute(k: K, block: (V?) -> V?): V? {
        val node = getNode(k)
        return node.lock.withLock {
            val current = node.list[k]
            val next = block(current)
            if (next == null) {
                node.list.remove(k)
            } else {
                node.list[k] = next
            }
            next
        }
    }

    suspend fun remove(k: K): V? {
        val node = values[hash(k)].value ?: return null
        return node.lock.withLock {
            node.list.remove(k)
        }
    }

    fun dropOldMap() {
        values = atomicArrayOfNulls(size)
    }
}