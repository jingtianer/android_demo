package com.jingtian.composedemo.dao

import androidx.room.Database
import androidx.room.ConstructedBy
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.jingtian.composedemo.dao.converter.BackgroundConfigConverter
import com.jingtian.composedemo.dao.converter.FileTypeConverter
import com.jingtian.composedemo.dao.converter.ItemRankConverter
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.dao.model.AlbumItem
import com.jingtian.composedemo.dao.model.AppThemePaletteItem
import com.jingtian.composedemo.dao.model.AutoIncreaseIdAllocatorItem
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.FileStorageInfo
import com.jingtian.composedemo.dao.model.LabelInfo
import com.jingtian.composedemo.main.http.dao.HttpServerDao
import com.jingtian.composedemo.main.http.dao.HttpServerEntity

@Database(
    entities = [
        Album::class,
        AlbumItem::class,
        FileInfo::class,
        LabelInfo::class,
        HttpServerEntity::class,
        FileStorageInfo::class,
        AppThemePaletteItem::class,
        AutoIncreaseIdAllocatorItem::class,
    ],
    version = 4
)
@ConstructedBy(RoomConstructor::class)
@TypeConverters(/* DateTypeConverter::class, */FileTypeConverter::class, ItemRankConverter::class, BackgroundConfigConverter::class)
abstract class DataBase: RoomDatabase() {
    companion object {
        const val INVALID_ID = -1L
        val dbImpl: DataBase by lazy {
            dbImplCreator()
                .addMigrations(object : Migration(2, 3) {
                    override fun migrate(connection: SQLiteConnection) {
                        connection.execSQL(
                            """
            CREATE TABLE IF NOT EXISTS ${AppThemePaletteDao.TABLE_NAME} (
                itemId INTEGER PRIMARY KEY AUTOINCREMENT,
                isDark INTEGER NOT NULL,
                appThemeBackgroundConfig TEXT not null,
                mainColor INTEGER NOT NULL
            )
        """.trimIndent()
                        )
                    }
                })
                .addMigrations(object : Migration(3, 4) {
                    override fun migrate(connection: SQLiteConnection) {
                        connection.execSQL(
                            """
                                CREATE TABLE IF NOT EXISTS ${AutoIncreaseIdAllocatorDao.TABLE_NAME} (
                                    itemId INTEGER PRIMARY KEY AUTOINCREMENT,
                                    itemKey TEXT NOT NULL,
                                )
                            """.trimIndent()
                        )
                        connection.execSQL(
                            """
                                CREATE UNIQUE INDEX index_allocator_itemKey
                                ON ${AutoIncreaseIdAllocatorDao.TABLE_NAME}(itemKey)
                            """.trimIndent()
                        )
                    }
                })
//            .addTypeConverter(DateTypeConverter())
            .addTypeConverter(FileTypeConverter())
            .addTypeConverter(ItemRankConverter())
            .addTypeConverter(BackgroundConfigConverter())
            .build()
        }

    }
    abstract fun getAlbumDao(): AlbumDao
    abstract fun getAlbumItemDao(): AlbumItemDao
    abstract fun getFileInfoDao(): FileInfoDao
    abstract fun getLabelInfoDao(): LabelInfoDao
    abstract fun getHttpServerDao(): HttpServerDao
    abstract fun getFileStorageDao(): FileStorageDao
    abstract fun getAppThemePaletteDao(): AppThemePaletteDao
    abstract fun getAutoIncreaseIdDao(): AutoIncreaseIdAllocatorDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object RoomConstructor: RoomDatabaseConstructor<DataBase>

expect fun dbImplCreator() : RoomDatabase.Builder<DataBase>
