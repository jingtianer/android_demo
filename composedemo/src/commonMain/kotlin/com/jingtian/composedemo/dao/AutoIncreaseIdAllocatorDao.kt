package com.jingtian.composedemo.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jingtian.composedemo.dao.model.AutoIncreaseIdAllocatorItem
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.concurrency.ConcurrentHashMap
import com.jingtian.composedemo.utils.concurrency.RefMutexMap
import com.jingtian.composedemo.utils.concurrency.RefMutexSet
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

@Dao
interface AutoIncreaseIdAllocatorDao {
    companion object {
        const val TABLE_NAME = "TB_AUTO_INCREASE_ID"
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(key: AutoIncreaseIdAllocatorItem): Long

    @Query("select itemId from $TABLE_NAME where itemKey = :key")
    suspend fun get(key: String): Long?

    @Query("delete from $TABLE_NAME where itemKey = :key")
    suspend fun release(key: String)

    @Query("select * from $TABLE_NAME")
    suspend fun queryAll(): List<AutoIncreaseIdAllocatorItem>
}

object AutoIncreaseIdAllocator {
    private val dao = DataBase.dbImpl.getAutoIncreaseIdDao()
    private val snapshot = ConcurrentHashMap<String, Long>(capacity = 10)

    suspend fun get(key: String): Long {
        return snapshot.getOrPut(key) { id->
            id ?: withContext(Dispatchers.IO) { dao.get(key) ?: dao.add(AutoIncreaseIdAllocatorItem(itemKey = key)) }
        }
    }

    suspend fun release(key: String) {
        withContext(Dispatchers.Main) {
            snapshot.remove(key)
        }
        withContext(Dispatchers.IO) {
            dao.release(key)
        }
    }
}