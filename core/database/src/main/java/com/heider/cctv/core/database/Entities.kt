package com.heider.cctv.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cameras")
data class CameraEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val manufacturer: String = "Genérica",
    val model: String = "",
    val host: String,
    val remoteVpnHost: String = "",
    val rtspPort: Int = 554,
    val onvifPort: Int = 80,
    val username: String = "",
    val encryptedPassword: String = "",
    val mainStreamPath: String = "/stream1",
    val subStreamPath: String = "",
    val useTcp: Boolean = true,
    val useRemoteVpn: Boolean = false,
    val onvifServiceUrl: String = "",
    val ptzProfileToken: String = "",
    val videoSourceToken: String = "",
    val supportsOnvif: Boolean = false,
    val supportsPtz: Boolean = false,
    val supportsTwoWayAudio: Boolean = false,
    val supportsNightMode: Boolean = false,
    val supportsSubStream: Boolean = false,
    val motionAlertsEnabled: Boolean = true,
    val motionSensitivity: Int = 60,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cameraId: Long,
    val cameraName: String,
    val filePath: String,
    val fileName: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val sizeBytes: Long,
    val triggerType: String
)

@Entity(tableName = "motion_events")
data class MotionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cameraId: Long,
    val cameraName: String,
    val timestampMillis: Long,
    val eventType: String,
    val intensityPercent: Int,
    val snapshotPath: String = "",
    val isRead: Boolean = false
)

@Entity(tableName = "recording_schedules")
data class RecordingScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cameraId: Long,
    val cameraName: String,
    val startHour: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val daysOfWeekCsv: String = "1,2,3,4,5,6,7",
    val enabled: Boolean = true
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val lockEnabled: Boolean = false,
    val passwordHash: String = "",
    val biometricEnabled: Boolean = false,
    val blockScreenshots: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val globalMotionSensitivity: Int = 60,
    val storageDirectoryUri: String = "",
    val maxStorageMb: Int = 4096,
    val autoDeleteOldest: Boolean = true,
    val defaultGridColumns: Int = 2
)
