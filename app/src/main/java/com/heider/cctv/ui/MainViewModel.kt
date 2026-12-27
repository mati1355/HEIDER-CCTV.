package com.heider.cctv.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.heider.cctv.HeiderCctvApp
import com.heider.cctv.core.database.AppSettingsEntity
import com.heider.cctv.core.database.CameraEntity
import com.heider.cctv.core.database.MotionEventEntity
import com.heider.cctv.core.database.RecordingEntity
import com.heider.cctv.core.motion.MotionDetector
import com.heider.cctv.core.ptz.NightModeOption
import com.heider.cctv.core.ptz.OnvifPtzController
import com.heider.cctv.core.ptz.PtzDirection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val app: HeiderCctvApp) : ViewModel() {

    private val ptzController = OnvifPtzController()
    private val motionDetectors = mutableMapOf<Long, MotionDetector>()
    private val lastAlertTimestamp = mutableMapOf<Long, Long>()

    val cameras: StateFlow<List<CameraEntity>> = app.database.cameraDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = app.database.recordingDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalStorageBytes: StateFlow<Long> = app.database.recordingDao().observeTotalSizeBytes()
        .map { it ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val events: StateFlow<List<MotionEventEntity>> = app.database.motionEventDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlerts: StateFlow<Int> = app.database.motionEventDao().observeUnreadCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val settings: StateFlow<AppSettingsEntity> = app.database.appSettingsDao().observeSettings()
        .map { it ?: AppSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    fun addCamera(camera: CameraEntity) = viewModelScope.launch {
        app.database.cameraDao().insert(camera)
    }

    fun deleteCamera(camera: CameraEntity) = viewModelScope.launch {
        app.database.cameraDao().delete(camera)
    }

    fun updateSettings(updated: AppSettingsEntity) = viewModelScope.launch {
        app.database.appSettingsDao().upsert(updated)
    }

    fun saveSnapshot(camera: CameraEntity, bitmap: Bitmap) = viewModelScope.launch {
        app.recordingManager.saveSnapshot(camera.id, camera.name, bitmap)
    }

    fun deleteRecording(recording: RecordingEntity) = viewModelScope.launch {
        app.recordingManager.deleteRecording(recording)
    }

    fun markAllAlertsRead() = viewModelScope.launch {
        app.database.motionEventDao().markAllRead()
    }

    fun clearAlerts() = viewModelScope.launch {
        app.database.motionEventDao().clearAll()
    }

    fun analyzeFrameForMotion(camera: CameraEntity, bitmap: Bitmap) {
        if (!camera.motionAlertsEnabled) return
        val detector = motionDetectors.getOrPut(camera.id) { MotionDetector() }
        val sensitivity = settings.value.globalMotionSensitivity
        val result = detector.analyzeBitmap(bitmap, sensitivity)
        if (result.detected) {
            val now = System.currentTimeMillis()
            val last = lastAlertTimestamp[camera.id] ?: 0L
            if (now - last >= 15_000L) {
                lastAlertTimestamp[camera.id] = now
                viewModelScope.launch {
                    app.database.motionEventDao().insert(
                        MotionEventEntity(
                            cameraId = camera.id,
                            cameraName = camera.name,
                            timestampMillis = now,
                            eventType = "MOVIMIENTO_LOCAL",
                            intensityPercent = result.changePercent
                        )
                    )
                    if (settings.value.notificationsEnabled) {
                        app.notificationHelper.sendMotionAlert(camera.name, result.changePercent)
                    }
                }
            }
        }
    }

    fun sendPtzMove(camera: CameraEntity, direction: PtzDirection) = viewModelScope.launch {
        if (!camera.supportsPtz || camera.onvifServiceUrl.isBlank()) return@launch
        val pass = app.cryptoManager.decrypt(camera.encryptedPassword)
        ptzController.move(camera.onvifServiceUrl, camera.ptzProfileToken, camera.username, pass, direction)
    }

    fun sendPtzStop(camera: CameraEntity) = viewModelScope.launch {
        if (!camera.supportsPtz || camera.onvifServiceUrl.isBlank()) return@launch
        val pass = app.cryptoManager.decrypt(camera.encryptedPassword)
        ptzController.stop(camera.onvifServiceUrl, camera.ptzProfileToken, camera.username, pass)
    }

    fun setNightMode(camera: CameraEntity, mode: NightModeOption) = viewModelScope.launch {
        if (!camera.supportsNightMode || camera.onvifServiceUrl.isBlank()) return@launch
        val pass = app.cryptoManager.decrypt(camera.encryptedPassword)
        ptzController.setNightMode(camera.onvifServiceUrl, camera.videoSourceToken, camera.username, pass, mode)
    }

    class Factory(private val app: HeiderCctvApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(app) as T
    }
}
