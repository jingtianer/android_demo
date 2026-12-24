import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.multiplatform.LOG_LEVEL_ERROR
import com.jingtian.composedemo.multiplatform.LOG_LEVEL_VERBOSE
import com.jingtian.composedemo.multiplatform.LogLevel
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

@OptIn(ExperimentalContracts::class)
inline fun <T> runOnBuildType(
    debug: () -> T,
    release: () -> T
) : T {
    contract {
        callsInPlace(debug, InvocationKind.EXACTLY_ONCE)
    }
    return debug()
}

const val LOG_LEVEL: LogLevel = LOG_LEVEL_VERBOSE
