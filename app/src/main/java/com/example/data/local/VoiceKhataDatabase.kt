package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CatalogItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VoiceKhataDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao

    companion object {
        const val MAX_ITEM_CAPACITY = 20_000

        @Volatile
        private var instance: VoiceKhataDatabase? = null

        fun getInstance(context: Context): VoiceKhataDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoiceKhataDatabase::class.java,
                    "voicekhata_catalog.db"
                ).build().also { instance = it }
            }
        }
    }
}
