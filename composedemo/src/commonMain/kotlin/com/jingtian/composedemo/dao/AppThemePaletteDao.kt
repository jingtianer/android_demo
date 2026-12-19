package com.jingtian.composedemo.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.jingtian.composedemo.dao.model.AppThemePaletteItem
import kotlinx.coroutines.flow.Flow

@Dao
interface AppThemePaletteDao {
    companion object {
        const val TABLE_NAME = "TB_APP_THEME_PALETTE"
    }

    @Query("select * from $TABLE_NAME where isDark = :isDark")
    fun getAll(isDark: Boolean): Flow<List<AppThemePaletteItem>>

    @Query("select * from $TABLE_NAME where isDark = :isDark")
    suspend fun getAllList(isDark: Boolean): List<AppThemePaletteItem>

    @Update
    suspend fun update(appThemePaletteItem: AppThemePaletteItem)

    @Delete
    suspend fun delete(appThemePaletteItem: AppThemePaletteItem)

    @Insert
    suspend fun insert(appThemePaletteItem: AppThemePaletteItem): Long
}