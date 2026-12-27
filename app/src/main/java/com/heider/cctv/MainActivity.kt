package com.heider.cctv

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.heider.cctv.core.security.PasswordHasher
import com.heider.cctv.feature.cameras.AddCameraWizardScreen
import com.heider.cctv.feature.settings.SettingsScreen
import com.heider.cctv.ui.AlertsScreen
import com.heider.cctv.ui.AppLockScreen
import com.heider.cctv.ui.DevicesListScreen
import com.heider.cctv.ui.HomeDashboardScreen
import com.heider.cctv.ui.LiveViewScreen
import com.heider.cctv.ui.MainViewModel
import com.heider.cctv.ui.RecordingsScreen
import com.heider.cctv.ui.theme.HeiderCctvTheme

class MainActivity : FragmentActivity() {

    private val app by lazy { application as HeiderCctvApp }
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory(app) }

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            viewModel.updateSettings(viewModel.settings.value.copy(storageDirectoryUri = uri.toString()))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            HeiderCctvTheme {
                val cameras by viewModel.cameras.collectAsState()
                val recordings by viewModel.recordings.collectAsState()
                val totalStorageBytes by viewModel.totalStorageBytes.collectAsState()
                val events by viewModel.events.collectAsState()
                val unreadAlerts by viewModel.unreadAlerts.collectAsState()
                val settings by viewModel.settings.collectAsState()

                var currentRoute by remember { mutableStateOf("home") }
                var unlocked by remember { mutableStateOf(false) }

                LaunchedEffect(settings.blockScreenshots) {
                    if (settings.blockScreenshots) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                if (settings.lockEnabled && settings.passwordHash.isNotBlank() && !unlocked) {
                    AppLockScreen(
                        biometricEnabled = settings.biometricEnabled && app.biometricAuthHelper.isBiometricAvailable(this),
                        onVerifyPassword = { PasswordHasher.verifyPassword(it, settings.passwordHash) },
                        onBiometricClick = {
                            app.biometricAuthHelper.authenticate(
                                activity = this,
                                onSuccess = { unlocked = true },
                                onError = {}
                            )
                        },
                        onUnlocked = { unlocked = true }
                    )
                } else {
                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = currentRoute == "home",
                                    onClick = { currentRoute = "home" },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                                    label = { Text("Inicio") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "live",
                                    onClick = { currentRoute = "live" },
                                    icon = { Icon(Icons.Default.Videocam, contentDescription = "Directo") },
                                    label = { Text("Directo") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "recordings",
                                    onClick = { currentRoute = "recordings" },
                                    icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "Grabaciones") },
                                    label = { Text("Videos") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "alerts",
                                    onClick = { currentRoute = "alerts" },
                                    icon = { Icon(Icons.Default.Notifications, contentDescription = "Alertas") },
                                    label = { Text("Alertas") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "devices",
                                    onClick = { currentRoute = "devices" },
                                    icon = { Icon(Icons.Default.Devices, contentDescription = "Dispositivos") },
                                    label = { Text("Equipos") }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == "settings",
                                    onClick = { currentRoute = "settings" },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Ajustes") },
                                    label = { Text("Ajustes") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (currentRoute) {
                                "home" -> HomeDashboardScreen(
                                    cameras = cameras,
                                    unreadAlerts = unreadAlerts,
                                    onNavigate = { currentRoute = it }
                                )
                                "add_camera" -> AddCameraWizardScreen(
                                    cryptoManager = app.cryptoManager,
                                    onSaveCamera = {
                                        viewModel.addCamera(it)
                                        currentRoute = "live"
                                    },
                                    onCancel = { currentRoute = "home" }
                                )
                                "live" -> LiveViewScreen(
                                    cameras = cameras,
                                    cryptoManager = app.cryptoManager,
                                    onSnapshot = { cam, bmp -> viewModel.saveSnapshot(cam, bmp) },
                                    onFrameForMotion = { cam, bmp -> viewModel.analyzeFrameForMotion(cam, bmp) },
                                    onPtzMove = { cam, dir -> viewModel.sendPtzMove(cam, dir) },
                                    onPtzStop = { cam -> viewModel.sendPtzStop(cam) },
                                    onNightMode = { cam, mode -> viewModel.setNightMode(cam, mode) },
                                    onAddCamera = { currentRoute = "add_camera" }
                                )
                                "recordings" -> RecordingsScreen(
                                    recordings = recordings,
                                    totalSizeBytes = totalStorageBytes,
                                    onDelete = { viewModel.deleteRecording(it) },
                                    onExport = { ctx, rec ->
                                        app.recordingManager.buildExportIntent(rec, "${packageName}.fileprovider")?.let { intent ->
                                            ctx.startActivity(Intent.createChooser(intent, "Exportar archivo"))
                                        }
                                    }
                                )
                                "alerts" -> AlertsScreen(
                                    events = events,
                                    onMarkAllRead = { viewModel.markAllAlertsRead() },
                                    onClearAll = { viewModel.clearAlerts() }
                                )
                                "devices" -> DevicesListScreen(
                                    cameras = cameras,
                                    onAddCamera = { currentRoute = "add_camera" },
                                    onDeleteCamera = { viewModel.deleteCamera(it) }
                                )
                                "settings" -> SettingsScreen(
                                    settings = settings,
                                    networkStatus = app.remoteAccessMonitor.checkStatus(),
                                    biometricAvailable = app.biometricAuthHelper.isBiometricAvailable(this@MainActivity),
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onSelectStorageFolder = { folderPicker.launch(null) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
