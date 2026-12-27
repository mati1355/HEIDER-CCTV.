package com.heider.cctv.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class NotificationHelper(private val context: Context) {

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Alertas de movimiento y seguridad",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones inmediatas cuando una cámara detecta movimiento o desconexión."
            }
            val recordingChannel = NotificationChannel(
                CHANNEL_RECORDING,
                "Grabaciones programadas",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Estado de grabaciones locales en curso."
            }
            manager.createNotificationChannel(alertsChannel)
            manager.createNotificationChannel(recordingChannel)
        }
    }

    fun sendMotionAlert(cameraName: String, intensityPercent: Int) {
        ensureChannels()
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("HEIDER CCTV: Movimiento detectado")
            .setContentText("Cámara $cameraName registró actividad ($intensityPercent%).")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }

    companion object {
        const val CHANNEL_ALERTS = "heider_cctv_alerts"
        const val CHANNEL_RECORDING = "heider_cctv_recording"
    }
}
