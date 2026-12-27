package com.heider.cctv.core.recording

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.heider.cctv.core.database.RecordingDao
import com.heider.cctv.core.database.RecordingEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Administración local de grabaciones, capturas de pantalla, retención de espacio y exportación.
 */
class LocalRecordingManager(
    private val context: Context,
    private val recordingDao: RecordingDao
) {
    private val timeFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    fun getRecordingsDir(): File {
        val dir = File(context.getExternalFilesDir(null), "HEIDER_CCTV_Grabaciones")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun saveSnapshot(
        cameraId: Long,
        cameraName: String,
        bitmap: Bitmap
    ): RecordingEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val safeName = cameraName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "CAP_${safeName}_${timeFormat.format(Date(now))}.jpg"
        val outFile = File(getRecordingsDir(), fileName)

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }

        val entity = RecordingEntity(
            cameraId = cameraId,
            cameraName = cameraName,
            filePath = outFile.absolutePath,
            fileName = fileName,
            startTimeMillis = now,
            endTimeMillis = now,
            durationSeconds = 0,
            sizeBytes = outFile.length(),
            triggerType = "CAPTURA"
        )
        val id = recordingDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun registerVideoRecording(
        cameraId: Long,
        cameraName: String,
        file: File,
        startMillis: Long,
        triggerType: String
    ): RecordingEntity = withContext(Dispatchers.IO) {
        val endMillis = System.currentTimeMillis()
        val entity = RecordingEntity(
            cameraId = cameraId,
            cameraName = cameraName,
            filePath = file.absolutePath,
            fileName = file.name,
            startTimeMillis = startMillis,
            endTimeMillis = endMillis,
            durationSeconds = ((endMillis - startMillis) / 1000L).coerceAtLeast(1L),
            sizeBytes = file.length(),
            triggerType = triggerType
        )
        val id = recordingDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun deleteRecording(recording: RecordingEntity) = withContext(Dispatchers.IO) {
        runCatching { File(recording.filePath).delete() }
        recordingDao.delete(recording)
    }

    suspend fun enforceStorageQuota(maxStorageMb: Int) = withContext(Dispatchers.IO) {
        val maxBytes = maxStorageMb.toLong() * 1024L * 1024L
        var total = getRecordingsDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        if (total <= maxBytes) return@withContext

        val oldest = recordingDao.getOldest(50)
        for (item in oldest) {
            if (total <= maxBytes) break
            val f = File(item.filePath)
            val len = f.length()
            if (f.delete()) {
                total -= len
            }
            recordingDao.delete(item)
        }
    }

    fun buildExportIntent(recording: RecordingEntity, authority: String): Intent? {
        val file = File(recording.filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(context, authority, file)
        val mime = if (recording.fileName.endsWith(".jpg", ignoreCase = true)) "image/jpeg" else "video/mp4"
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
