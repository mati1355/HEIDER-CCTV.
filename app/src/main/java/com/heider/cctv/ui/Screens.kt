package com.heider.cctv.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.heider.cctv.core.audio.TwoWayAudioManager
import com.heider.cctv.core.database.CameraEntity
import com.heider.cctv.core.database.MotionEventEntity
import com.heider.cctv.core.database.RecordingEntity
import com.heider.cctv.core.ptz.NightModeOption
import com.heider.cctv.core.ptz.PtzDirection
import com.heider.cctv.core.rtspplayer.RtspPlayerView
import com.heider.cctv.core.rtspplayer.RtspUrlBuilder
import com.heider.cctv.core.security.KeystoreCryptoManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    cameras: List<CameraEntity>,
    unreadAlerts: Int,
    onNavigate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Logotipo HEIDER CCTV",
                        tint = Color(0xFF0EA5E9),
                        modifier = Modifier.height(44.dp)
                    )
                    Column {
                        Text("HEIDER CCTV", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Videovigilancia profesional • 100% gratuita",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardShortcutCard("Mis cámaras (${cameras.size})", Modifier.weight(1f)) { onNavigate("devices") }
                DashboardShortcutCard("Agregar dispositivo", Modifier.weight(1f)) { onNavigate("add_camera") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardShortcutCard("Cámaras en directo", Modifier.weight(1f)) { onNavigate("live") }
                DashboardShortcutCard("Grabaciones", Modifier.weight(1f)) { onNavigate("recordings") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardShortcutCard("Alertas ($unreadAlerts nuevas)", Modifier.weight(1f)) { onNavigate("alerts") }
                DashboardShortcutCard("Configuración", Modifier.weight(1f)) { onNavigate("settings") }
            }
        }

        if (cameras.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Aún no tienes cámaras registradas", fontWeight = FontWeight.Bold)
                        Text(
                            "Usa el asistente para buscar cámaras ONVIF automáticamente en tu Wi-Fi o conectar una cámara IP / DVR / NVR por RTSP.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(onClick = { onNavigate("add_camera") }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text("  Agregar mi primera cámara")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardShortcutCard(title: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.CenterStart) {
            Text(title, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun LiveViewScreen(
    cameras: List<CameraEntity>,
    cryptoManager: KeystoreCryptoManager,
    onSnapshot: (CameraEntity, Bitmap) -> Unit,
    onFrameForMotion: (CameraEntity, Bitmap) -> Unit,
    onPtzMove: (CameraEntity, PtzDirection) -> Unit,
    onPtzStop: (CameraEntity) -> Unit,
    onNightMode: (CameraEntity, NightModeOption) -> Unit,
    onAddCamera: () -> Unit
) {
    var gridSize by remember { mutableIntStateOf(1) }
    var selectedCameraId by remember { mutableStateOf<Long?>(null) }
    var useSubStream by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(true) }
    var isTalking by remember { mutableStateOf(false) }
    var lastFrame by remember { mutableStateOf<Bitmap?>(null) }
    val audioManager = remember { TwoWayAudioManager() }
    val scope = rememberCoroutineScope()

    if (cameras.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("No hay cámaras para visualizar en directo.")
                Button(onClick = onAddCamera) { Text("Agregar cámara") }
            }
        }
        return
    }

    val selectedCamera = cameras.firstOrNull { it.id == selectedCameraId } ?: cameras.first()

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(1 to "1", 4 to "4", 9 to "9", 16 to "16").forEach { (count, label) ->
                FilterChip(
                    selected = gridSize == count,
                    onClick = { gridSize = count },
                    label = { Text("Vista $label") }
                )
            }
        }

        if (gridSize == 1) {
            val host = if (selectedCamera.useRemoteVpn && selectedCamera.remoteVpnHost.isNotBlank()) {
                selectedCamera.remoteVpnHost
            } else {
                selectedCamera.host
            }
            val path = if (useSubStream && selectedCamera.supportsSubStream) {
                selectedCamera.subStreamPath
            } else {
                selectedCamera.mainStreamPath
            }
            val url = RtspUrlBuilder.build(
                host = host,
                port = selectedCamera.rtspPort,
                streamPath = path,
                username = selectedCamera.username,
                password = cryptoManager.decrypt(selectedCamera.encryptedPassword)
            )

            RtspPlayerView(
                rtspUrl = url,
                cameraName = selectedCamera.name,
                useTcp = selectedCamera.useTcp,
                muted = muted,
                enableZoom = true,
                onFrameAvailable = { bmp ->
                    lastFrame = bmp
                    onFrameForMotion(selectedCamera, bmp)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { muted = !muted }) {
                    Icon(if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, contentDescription = "Altavoz")
                }
                IconButton(onClick = { lastFrame?.let { onSnapshot(selectedCamera, it) } }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Captura")
                }
                if (selectedCamera.supportsSubStream) {
                    OutlinedButton(onClick = { useSubStream = !useSubStream }) {
                        Text(if (useSubStream) "Calidad: Fluida" else "Calidad: HD")
                    }
                }
                if (selectedCamera.supportsTwoWayAudio) {
                    IconButton(
                        onClick = {
                            if (isTalking) {
                                audioManager.stopTalk()
                                isTalking = false
                            } else {
                                isTalking = true
                                audioManager.startTalk(scope, onEncodedChunk = {}, onError = { isTalking = false })
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = "Micrófono",
                            tint = if (isTalking) Color(0xFFEF4444) else Color.White
                        )
                    }
                }
            }

            if (selectedCamera.supportsPtz) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Control PTZ (ONVIF)", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onPtzMove(selectedCamera, PtzDirection.LEFT) }) { Text("◀") }
                            OutlinedButton(onClick = { onPtzMove(selectedCamera, PtzDirection.UP) }) { Text("▲") }
                            OutlinedButton(onClick = { onPtzStop(selectedCamera) }) { Text("Detener") }
                            OutlinedButton(onClick = { onPtzMove(selectedCamera, PtzDirection.DOWN) }) { Text("▼") }
                            OutlinedButton(onClick = { onPtzMove(selectedCamera, PtzDirection.RIGHT) }) { Text("▶") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onPtzMove(selectedCamera, PtzDirection.ZOOM_IN) }) { Text("Zoom +") }
                            OutlinedButton(onClick = { onPtzMove(selectedCamera, PtzDirection.ZOOM_OUT) }) { Text("Zoom -") }
                        }
                    }
                }
            }

            if (selectedCamera.supportsNightMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NightModeOption.entries.forEach { opt ->
                        OutlinedButton(onClick = { onNightMode(selectedCamera, opt) }) {
                            Text(opt.label)
                        }
                    }
                }
            }
        } else {
            val cols = when (gridSize) {
                4 -> 2
                9 -> 3
                else -> 4
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(cameras.take(gridSize), key = { it.id }) { cam ->
                    val url = RtspUrlBuilder.build(
                        host = cam.host,
                        port = cam.rtspPort,
                        streamPath = if (cam.supportsSubStream) cam.subStreamPath else cam.mainStreamPath,
                        username = cam.username,
                        password = cryptoManager.decrypt(cam.encryptedPassword)
                    )
                    Box(
                        modifier = Modifier
                            .aspectRatio(16f / 9f)
                            .clickable {
                                selectedCameraId = cam.id
                                gridSize = 1
                            }
                    ) {
                        RtspPlayerView(
                            rtspUrl = url,
                            cameraName = cam.name,
                            useTcp = cam.useTcp,
                            muted = true,
                            enableZoom = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DevicesListScreen(
    cameras: List<CameraEntity>,
    onAddCamera: () -> Unit,
    onDeleteCamera: (CameraEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dispositivos registrados", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = onAddCamera) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" Agregar")
            }
        }

        if (cameras.isEmpty()) {
            Text("No hay dispositivos registrados todavía.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cameras, key = { it.id }) { cam ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cam.name, fontWeight = FontWeight.Bold)
                                Text("${cam.host}:${cam.rtspPort}${cam.mainStreamPath}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "ONVIF: ${if (cam.supportsOnvif) "Sí" else "No"} • PTZ: ${if (cam.supportsPtz) "Sí" else "No"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            IconButton(onClick = { onDeleteCamera(cam) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar cámara", tint = Color(0xFFEF4444))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordingsScreen(
    recordings: List<RecordingEntity>,
    totalSizeBytes: Long,
    onDelete: (RecordingEntity) -> Unit,
    onExport: (Context, RecordingEntity) -> Unit
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = recordings.filter {
        searchQuery.isBlank() ||
            it.cameraName.contains(searchQuery, ignoreCase = true) ||
            dateFormat.format(Date(it.startTimeMillis)).contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Grabaciones y capturas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Espacio ocupado: ${String.format(Locale.US, "%.2f", totalSizeBytes / (1024.0 * 1024.0))} MB",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF94A3B8)
        )
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar por cámara o fecha (ej. 27/12/2026)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (filtered.isEmpty()) {
            Text("No se encontraron grabaciones o capturas.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { rec ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.cameraName} • ${rec.triggerType}", fontWeight = FontWeight.Bold)
                                Text(dateFormat.format(Date(rec.startTimeMillis)), style = MaterialTheme.typography.bodySmall)
                                Text(rec.fileName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            }
                            Row {
                                IconButton(onClick = { onExport(context, rec) }) {
                                    Icon(Icons.Default.Share, contentDescription = "Exportar")
                                }
                                IconButton(onClick = { onDelete(rec) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color(0xFFEF4444))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlertsScreen(
    events: List<MotionEventEntity>,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Historial de alertas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onMarkAllRead) { Text("Marcar leídas") }
            OutlinedButton(onClick = onClearAll) { Text("Limpiar historial") }
        }
        if (events.isEmpty()) {
            Text("No hay alertas registradas.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(events, key = { it.id }) { ev ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFFF59E0B))
                            Column {
                                Text("${ev.cameraName} • ${ev.eventType}", fontWeight = FontWeight.Bold)
                                Text(
                                    "${dateFormat.format(Date(ev.timestampMillis))} • Intensidad: ${ev.intensityPercent}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppLockScreen(
    biometricEnabled: Boolean,
    onVerifyPassword: (String) -> Boolean,
    onBiometricClick: () -> Unit,
    onUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1120))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF0EA5E9), modifier = Modifier.height(56.dp))
            Text("HEIDER CCTV", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Acceso protegido", color = Color(0xFF94A3B8))

            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it; error = null },
                label = { Text("Contraseña de acceso") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall) }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (onVerifyPassword(pin)) {
                        onUnlocked()
                    } else {
                        error = "Contraseña incorrecta."
                    }
                }
            ) {
                Text("Desbloquear")
            }

            if (biometricEnabled) {
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onBiometricClick) {
                    Text("Usar huella o rostro")
                }
            }
        }
    }
}
