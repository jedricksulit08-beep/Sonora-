package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DownloadedTrackEntity::class,
        LocalPlaylistEntity::class,
        LocalPlaylistTrackEntity::class,
        LocalLikedTrackEntity::class,
        LocalSearchHistoryEntity::class,
        CachedCatalogTrackEntity::class,
        CachedOwnerUpdateEntity::class,
        RecentPlayedTrackEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun sonoraDao(): SonoraDao

    companion object {
        @Volatile
        private var INSTANCE: SonoraDatabase? = null

        fun getInstance(context: Context): SonoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonoraDatabase::class.java,
                    "sonora_offline_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
