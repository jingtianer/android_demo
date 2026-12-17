package com.jingtian.composedemo.multiplatform

import com.jingtian.composedemo.BuildKonfig
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract


typealias LogLevel = Int


const val PREFIX_ERROR = "\uD83D\uDD34 E"
const val PREFIX_WARN = "\uD83D\uDFE0 W"
const val PREFIX_DEBUG = "\uD83D\uDD35 D"
const val PREFIX_WTF = "\uD83D\uDEBE WFT"
const val PREFIX_INFO = "\uD83D\uDFE2 I"
const val PREFIX_VERBOSE = "\uD83D\uDFE1 V"

const val LOG_LEVEL_NONE = -1
const val LOG_LEVEL_ERROR = 0
const val LOG_LEVEL_WARN = 1
const val LOG_LEVEL_DEBUG = 2
const val LOG_LEVEL_WTF = 3
const val LOG_LEVEL_INFO = 4
const val LOG_LEVEL_VERBOSE = 5

const val LOG_LEVEL: LogLevel = LOG_LEVEL_VERBOSE

expect fun printLog(level: LogLevel, tag: String, msg: String)
expect fun printLog(level: LogLevel, tag: String, msg: String, t: Throwable?)

fun logE(tag: String, msg: String, t: Throwable) {
    if (LOG_LEVEL_ERROR <= LOG_LEVEL) {
        printLog(LOG_LEVEL_ERROR, tag, msg, t)
    }
}

@OptIn(ExperimentalContracts::class)
inline fun logD(tag: String, msg: () -> String) {
    contract {
        callsInPlace(msg, InvocationKind.AT_MOST_ONCE)
    }
    if (LOG_LEVEL_DEBUG <= LOG_LEVEL) {
        printLog(LOG_LEVEL_DEBUG, tag, msg())
    }
}

inline fun logD(tag: String, msg: String) {
    if (LOG_LEVEL_DEBUG <= LOG_LEVEL) {
        printLog(LOG_LEVEL_DEBUG, tag, msg)
    }
}

@OptIn(ExperimentalContracts::class)
inline fun logI(tag: String, crossinline msg: () -> String) {
    contract {
        callsInPlace(msg, InvocationKind.AT_MOST_ONCE)
    }
    if (LOG_LEVEL_INFO <= LOG_LEVEL) {
        printLog(LOG_LEVEL_INFO, tag, msg())
    }
}