package com.jingtian.composedemo.utils

import com.jingtian.composedemo.multiplatform.logD
import runOnBuildType
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
inline fun <T> timeCost(tag: () -> String, block: () -> T): T {
    return runOnBuildType(
        debug = {
            val startTime = Clock.System.now().toEpochMilliseconds()
            val ret = block()
            val duration = Clock.System.now().toEpochMilliseconds() - startTime
            logD("MultiplatformAudioPlayer") {
                "[${tag()}] timeCost: $duration"
            }
            ret
        },
        release = {
            block()
        }
    )
}