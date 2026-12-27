package com.heider.cctv.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CameraEntity::class,
        RecordingEntity::class,
        MotionEventEntity::class,
        RecordingScheduleEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HeiderCctvDatabase : RoomDatabase() {
    abstract fun cameraDao(): CameraDao
    abstract fun recordingDao(): RecordingDao
    abstract fun motionEventDao(): MotionEventDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: HeiderCctvDatabase? = null

        fun getInstance(context: Context): HeiderCctvDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HeiderCctvDatabase::class.java,
                    "heider_cctv.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
