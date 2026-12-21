package com.jingtian.composedemo.dao.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.jingtian.composedemo.dao.AutoIncreaseIdAllocatorDao
import kotlinx.serialization.Serializable

@Entity(
    tableName = AutoIncreaseIdAllocatorDao.TABLE_NAME,
    indices = [Index(value = ["itemKey"], unique = true)],
)
@Serializable
class AutoIncreaseIdAllocatorItem(
    @PrimaryKey(autoGenerate = true)
    var itemId: Long? = null,
    var itemKey: String = ""
)