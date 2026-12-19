package com.jingtian.composedemo.dao.converter

import androidx.room.ProvidedTypeConverter
import androidx.room.TypeConverter
import com.jingtian.composedemo.dao.model.ItemRank
import com.jingtian.composedemo.utils.BackgroundConfig
import kotlinx.serialization.json.Json

@ProvidedTypeConverter
class BackgroundConfigConverter {
    val json = Json { ignoreUnknownKeys = true }
    @TypeConverter
    fun toBackgroundConfig(jsonString: String): BackgroundConfig {
        return json.decodeFromString(jsonString)
    }

    @TypeConverter
    fun fromBackgroundConfig(backgroundConfig: BackgroundConfig): String {
        return json.encodeToString(backgroundConfig)
    }
}