package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedLocationEntity::class,
        WeatherCacheEntity::class,
        AlertHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class NewWeatherDatabase : RoomDatabase() {
    abstract fun weatherDao(): WeatherDao

    companion object {
        @Volatile
        private var INSTANCE: NewWeatherDatabase? = null

        fun getInstance(context: Context): NewWeatherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NewWeatherDatabase::class.java,
                    "new_weather_db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
