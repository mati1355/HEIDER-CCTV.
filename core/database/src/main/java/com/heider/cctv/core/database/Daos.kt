package com.heider.cctv.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CameraDao {
    @Query("SELECT * FROM cameras ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CameraEntity>>

    @Query("SELECT * FROM cameras ORDER BY createdAt DESC")
    suspend fun getAll(): List<CameraEntity>

    @Query("SELECT * FROM cameras WHERE id = :id")
    suspend fun getById(id: Long): CameraEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(camera: CameraEntity): Long

    @Update
    suspend fun update(camera: CameraEntity)

    @Delete
    suspend fun delete(camera: CameraEntity)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY startTimeMillis DESC")
    fun observeAll(): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE startTimeMillis BETWEEN :fromMillis AND :toMillis ORDER BY startTimeMillis DESC")
    fun observeByDateRange(fromMillis: Long, toMillis: Long): Flow<List<RecordingEntity>>

    @Query("SELECT SUM(sizeBytes) FROM recordings")
    fun observeTotalSizeBytes(): Flow<Long?>

    @Query("SELECT * FROM recordings ORDER BY startTimeMillis ASC LIMIT :limit")
    suspend fun getOldest(limit: Int): List<RecordingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: RecordingEntity): Long

    @Delete
    suspend fun delete(recording: RecordingEntity)
}

@Dao
interface MotionEventDao {
    @Query("SELECT * FROM motion_events ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAll(): Flow<List<MotionEventEntity>>

    @Query("SELECT COUNT(*) FROM motion_events WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: MotionEventEntity): Long

    @Query("UPDATE motion_events SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM motion_events")
    suspend fun clearAll()
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM recording_schedules ORDER BY startHour, startMinute")
    fun observeAll(): Flow<List<RecordingScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: RecordingScheduleEntity): Long

    @Update
    suspend fun update(schedule: RecordingScheduleEntity)

    @Delete
    suspend fun delete(schedule: RecordingScheduleEntity)
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}
