package com.jingtian.composedemo.multiplatform

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty

interface IMultiplatformSharedPreferences<T> {
    fun asState(): State<T>

    fun asMutableState(): ReadWriteProperty<Any?, T>
}

interface IKVMultiplatformSharedPreference<K, V> {

    fun asState(): Map<K, V>

    fun asState(key: String, defaultValue: V): ReadOnlyProperty<Any?, V> {
        return asMutableState(key, defaultValue)
    }

    fun asMutableState(key: String, defaultValue: V): ReadWriteProperty<Any?, V>
}