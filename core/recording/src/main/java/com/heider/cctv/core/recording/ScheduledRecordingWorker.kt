package com.heider.cctv.core.recording

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.heider.cctv.core.database.HeiderCctvDatabase
import java.util.concurrent.TimeUnit

/**
 * Worker de WorkManager para verificar cuotas de almacenamiento y tareas programadas.
 */
class ScheduledRecordingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = HeiderCctvDatabase.getInstance(applicationContext)
        val settings = db.appSettingsDao().getSettings()
        if (settings?.autoDeleteOldest == true) {
            val manager = LocalRecordingManager(applicationContext, db.recordingDao())
            manager.enforceStorageQuota(settings.maxStorageMb)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "heider_cctv_maintenance_worker"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ScheduledRecordingWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
