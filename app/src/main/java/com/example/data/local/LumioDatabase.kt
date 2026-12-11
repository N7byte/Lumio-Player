package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VideoEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        PerVideoSettingsEntity::class,
        DownloadTaskEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LumioDatabase : RoomDatabase() {
    abstract fun lumioDao(): LumioDao

    companion object {
        @Volatile
        private var instance: LumioDatabase? = null

        fun getInstance(context: Context): LumioDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumioDatabase::class.java,
                    "lumio_media.db"
                ).build().also { instance = it }
            }
        }
    }
}
