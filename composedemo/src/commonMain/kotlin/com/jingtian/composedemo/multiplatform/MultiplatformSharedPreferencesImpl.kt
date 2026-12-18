package com.jingtian.composedemo.multiplatform

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.createNewFile
import com.jingtian.composedemo.utils.delete
import com.jingtian.composedemo.utils.deleteRecursively
import com.jingtian.composedemo.utils.ensureDir
import com.jingtian.composedemo.utils.ensureFileExists
import com.jingtian.composedemo.utils.ensureNewFileExists
import com.jingtian.composedemo.utils.exists
import com.jingtian.composedemo.utils.getFileStorageRootDir
import com.jingtian.composedemo.utils.isDirectory
import com.jingtian.composedemo.utils.mkdirs
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.Serializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class KVStorage<V : Any>(
    name: String,
    vSerializer: KSerializer<V>,
) : IKVMultiplatformSharedPreference<String, V> {
    private val storage = BaseMultiplatformSharedPreferences(
        name = name,
        kSerializer = MapSerializer(String.serializer(), vSerializer),
        json = Json { ignoreUnknownKeys = true }
    )
    private val snapshot: SnapshotStateMap<String, V> =
        SnapshotStateMap<String, V>().also {
            it.putAll(storage.readFile { mutableMapOf() })
        }

    fun clear() {
        storage.update {
            storage.clear()
            snapshot.clear()
        }
    }


    operator fun get(key: String): V? {
        return snapshot[key]
    }

    operator fun set(key: String, value: V) {
        snapshot[key] = value
        storage.update {
            storage.setValue(snapshot)
        }
    }

    fun remove(key: String) {
        storage.update {
            snapshot.remove(key)
            storage.setValue(snapshot)
        }
    }

    override fun asMutableState(key: String, defaultValue: V): ReadWriteProperty<Any?, V> {
        return object : ReadWriteProperty<Any?, V> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): V {
                return this@KVStorage[key] ?: defaultValue
            }

            override fun setValue(thisRef: Any?, property: KProperty<*>, value: V) {
                this@KVStorage[key] = value
            }
        }
    }

    override fun asState(): Map<String, V> {
        return snapshot
    }
}

class MultiplatformSharedPreferences<C : Any>(
    name: String,
    kSerializer: KSerializer<C>,
    private val defaultValue: C,
    json: Json = Json { ignoreUnknownKeys = true },
) : IMultiplatformSharedPreferences<C>, ReadWriteProperty<Any?, C> {
    private val storage = BaseMultiplatformSharedPreferences<C>(
        name = name,
        kSerializer = kSerializer,
        json = json,
    )
    private val snapshot: MutableState<C> = mutableStateOf(storage.readFile { defaultValue })
    private var value by snapshot

    fun clear() {
        value = defaultValue
        storage.update {
            storage.clear()
        }
    }

    override fun asState(): State<C> {
        return snapshot
    }

    override fun asMutableState(): ReadWriteProperty<Any?, C> {
        return this
    }

    override fun getValue(thisRef: Any?, property: KProperty<*>): C {
        return this.snapshot.value
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: C) {
        this.snapshot.value = value
        storage.update {
            storage.setValue(value)
        }
    }
}

class AtomicJob {
    val lock = SynchronizedObject()
    var job: Job? = null

    @OptIn(ExperimentalContracts::class)
    inline fun runTask(crossinline block: () -> Unit) {
        contract {
            callsInPlace(block, InvocationKind.AT_MOST_ONCE)
        }
        synchronized(lock) {
            this.job?.cancel()
            val job = CoroutineUtils.runIOTask({
                synchronized(lock) {
                    block()
                }
            })
            job.invokeOnCompletion {
                if (job === this.job) {
                    synchronized(lock) {
                        if (job === this.job) {
                            this.job = null
                        }
                    }
                }
            }
            this.job = job
        }
    }

    @OptIn(ExperimentalContracts::class)
    inline fun <T> withLock(crossinline block: () -> T): T {
        contract {
            callsInPlace(block, InvocationKind.AT_MOST_ONCE)
        }
        return synchronized(lock) { block() }
    }
}

private class BaseMultiplatformSharedPreferences<C : Any>(
    name: String,
    val kSerializer: KSerializer<C>,
    val json: Json = Json { ignoreUnknownKeys = true },
) {
    val outfile = Path(spDir, name)

    init {
        outfile.ensureFileExists()
    }

    inline fun readFile(defaultValue: () -> C): C {
        val jsonData = SystemFileSystem.source(outfile).buffered().readString()
        return try {
            json.decodeFromString(kSerializer, jsonData)
        } catch (e: Exception) {
            defaultValue()
        }
    }

    private val job = AtomicJob()

    companion object {
        private val spDir = Path(getFileStorageRootDir(), "properties")

        init {
            spDir.ensureDir()
        }
    }

    fun setValue(newValue: C) {
        SystemFileSystem.sink(outfile).buffered().use {
            it.writeString(json.encodeToString(kSerializer, value = newValue))
            it.flush()
        }
    }

    fun clear() {
        outfile.delete()
    }


    @OptIn(ExperimentalContracts::class)
    inline fun update(crossinline block: () -> Unit) {
        contract {
            callsInPlace(block, InvocationKind.AT_MOST_ONCE)
        }
        job.runTask {
            runCatching { block() }
        }
    }
}

fun <V : Any> getJsonStorage(
    storageName: String,
    defaultValue: V,
    serializer: KSerializer<V>,
    jsonFormat: Json = Json { ignoreUnknownKeys = true },
) = MultiplatformSharedPreferences(
    name = storageName,
    kSerializer = serializer,
    defaultValue = defaultValue,
    json = jsonFormat
)

object GlobalAutoIncreaseIdStorage {
    val storage = KVStorage(
        name = "globalAutoIncreaseIdStorage",
        vSerializer = Long.serializer()
    )
}

fun getLongStorage(storageName: String): IKVMultiplatformSharedPreference<String, Long> {
    return KVStorage(
        name = storageName,
        vSerializer = Long.serializer()
    )
}
