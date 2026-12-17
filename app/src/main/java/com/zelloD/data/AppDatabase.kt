package com.zelloD.data

import android.content.Context
import androidx.room.*

class Converters {
    @TypeConverter
    fun fromStatus(status: DownloadItem.Status): String {
        return status.name
    }

    @TypeConverter
    fun toStatus(value: String): DownloadItem.Status {
        return try {
            DownloadItem.Status.valueOf(value)
        } catch (e: IllegalArgumentException) {
            DownloadItem.Status.PENDING
        }
    }
}

@Database(entities = [DownloadItem::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "zelodown_database"
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
