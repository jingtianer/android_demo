package com.jingtian.composedemo.utils.concurrency

import com.jingtian.composedemo.utils.CoroutineUtils
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.reflect.KProperty


class RefCntReference<T>(
    private val releaseDelay: Long = -1,
    private val onRelease: (T) -> Unit = {},
    private val creator: () -> T,
) {
    private var count = 0
    private var ref: T? = null
    private val lock = SynchronizedObject()

    fun acquire(): T? {
        synchronized(lock) {
            val ref = ref
            return if (ref == null) {
                count = 1
                create()
            } else {
                count++
                ref
            }
        }
    }

    private fun create(): T {
        return creator().also { this.ref = it }
    }

    fun dispose() {
        ref?.let {
            onRelease(it)
            ref = null
        }
    }

    @OptIn(ExperimentalContracts::class)
    inline fun <R> use(block: (T?) -> R): R {
        contract {
            callsInPlace(block, InvocationKind.AT_MOST_ONCE)
        }
        return try {
            block(acquire())
        } finally {
            release()
        }
    }

    fun peek(): T? {
        return ref
    }

    fun release() {
        val isLastRelease = synchronized(lock) {
            if (count > 0) {
                --count == 0
            } else {
                true
            }
        }
        if (isLastRelease) {
            CoroutineUtils.globalScope.launch(Dispatchers.Default) {
                if (releaseDelay > 0) {
                    delay(releaseDelay)
                }
                synchronized(lock) {
                    if (count == 0) {
                        dispose()
                    }
                }
            }
        }
    }
}