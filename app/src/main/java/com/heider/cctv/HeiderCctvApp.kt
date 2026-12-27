package com.heider.cctv

import android.app.Application
import com.heider.cctv.core.database.HeiderCctvDatabase
import com.heider.cctv.core.notifications.NotificationHelper
import com.heider.cctv.core.recording.LocalRecordingManager
import com.heider.cctv.core.recording.ScheduledRecordingWorker
import com.heider.cctv.core.remoteaccess.RemoteAccessMonitor
import com.heider.cctv.core.security.BiometricAuthHelper
import com.heider.cctv.core.security.KeystoreCryptoManager

class HeiderCctvApp : Application() {
    lateinit var database: HeiderCctvDatabase
    lateinit var cryptoManager: KeystoreCryptoManager
    lateinit var recordingManager: LocalRecordingManager
    lateinit var notificationHelper: NotificationHelper
    lateinit var remoteAccessMonitor: RemoteAccessMonitor
    lateinit var biometricAuthHelper: BiometricAuthHelper

    override fun onCreate() {
        super.onCreate()
        database = HeiderCctvDatabase.getInstance(this)
        cryptoManager = KeystoreCryptoManager()
        recordingManager = LocalRecordingManager(this, database.recordingDao())
        notificationHelper = NotificationHelper(this).apply { ensureChannels() }
        remoteAccessMonitor = RemoteAccessMonitor(this)
        biometricAuthHelper = BiometricAuthHelper()
        ScheduledRecordingWorker.schedule(this)
    }
}
