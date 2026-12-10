package com.jingtian.composedemo.utils.concurrency

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

class ArcAutoReleaseReference<T>(
    private val onRelease: (T) -> Unit = {},
    private val creator: () -> T,
) {
    companion object {
        private val UNUSED = Any()
    }
    private var count = 0
    private var state: Any? = UNUSED
    private val lock = SynchronizedObject()

    fun acquire(): T {
        return synchronized(lock) {
            if (state === UNUSED || count == 0) {
                creator().also { state = it; count = 1 }
            } else {
                (state as T).also { count++ }
            }
        }
    }

    @OptIn(ExperimentalContracts::class)
    inline fun <R> use(block: (T) -> R): R {
        contract {
            callsInPlace(block, InvocationKind.AT_MOST_ONCE)
        }
        val inst = acquire()
        return try {
            block(inst)
        } finally {
            release()
        }
    }

    fun release() {
        synchronized(lock) {
            val cur = state
            if (count <= 0) {
                return
            }
            if (count == 1) {
                state = UNUSED
                count = 0
                onRelease(cur as T)
            } else {
                count--
            }
        }
    }
}
