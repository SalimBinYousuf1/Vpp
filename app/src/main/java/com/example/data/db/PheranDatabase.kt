package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VideoEntity::class,
        HistoryEntity::class,
        BookmarkEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        SafFolderEntity::class,
        VideoSubtitlePrefEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PheranDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
    abstract fun historyDao(): HistoryDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun safFolderDao(): SafFolderDao
    abstract fun videoSubtitlePrefDao(): VideoSubtitlePrefDao

    companion object {
        fun create(context: Context): PheranDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PheranDatabase::class.java,
                "pheran.db"
            ).fallbackToDestructiveMigration(true).build()
        }
    }
}
