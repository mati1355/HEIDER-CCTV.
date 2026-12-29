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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

private data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val showDot: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun HomeDashboardScreen(
    cameras: List<CameraEntity>,
    unreadAlerts: Int,
    onNavigate: (String) -> Unit
) {
    var showQuickEntry by remember { mutableStateOf(false) }

    if (showQuickEntry) {
        QuickEntryOverlayScreen(
            unreadAlerts = unreadAlerts,
            onBack = { showQuickEntry = false },
            onNavigate = { route ->
                showQuickEntry = false
                onNavigate(route)
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Barra superior estilo "Mi hogar" con acciones rápidas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Mi hogar",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "HEIDER CCTV • Vigilancia local",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF94A3B8)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onNavigate("add_camera") }) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Escanear o agregar",
                            tint = Color(0xFF38BDF8)
                        )
                    }
                    IconButton(onClick = { onNavigate("add_camera") }) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = "Agregar cámara",
                            tint = Color(0xFF10B981)
                        )
                    }
                    IconButton(onClick = { onNavigate("live") }) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Vista en cuadrícula",
                            tint = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }

        // Fila de 5 accesos rápidos tipo barra de entrada rápida
        item {
            val quickRow = listOf(
                QuickActionItem(
                    title = "Directo",
                    icon = Icons.Default.Videocam,
                    tint = Color(0xFF0EA5E9),
                    onClick = { onNavigate("live") }
                ),
                QuickActionItem(
                    title = "Alertas",
                    icon = Icons.Default.Notifications,
                    tint = Color(0xFF3B82F6),
                    showDot = unreadAlerts > 0,
                    onClick = { onNavigate("alerts") }
                ),
                QuickActionItem(
                    title = "Buscar",
                    icon = Icons.Default.Search,
                    tint = Color(0xFF06B6D4),
                    onClick = { onNavigate("add_camera") }
                ),
                QuickActionItem(
                    title = "Equipos",
                    icon = Icons.Default.Security,
                    tint = Color(0xFF2563EB),
                    onClick = { onNavigate("devices") }
                ),
                QuickActionItem(
                    title = "Más",
                    icon = Icons.Default.MoreHoriz,
                    tint = Color(0xFF0284C7),
                    onClick = { showQuickEntry = true }
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickRow.forEach { action ->
                    QuickIconTile(
                        item = action,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Tarjeta de estado profesional HEIDER CCTV
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A5F))
                        )
                    )
                    .clickable { onNavigate(if (cameras.isEmpty()) "add_camera" else "live") }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Centro de Seguridad Local",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${cameras.size} cámara(s) • $unreadAlerts alerta(s) nueva(s) • Sin cuotas",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    Surface(
                        color = Color(0xFF0EA5E9).copy(alpha = 0.2f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier
                                .padding(10.dp)
                                .size(28.dp)
                        )
                    }
                }
            }
        }

        // Estado vacío con botón central verde "+" o lista de cámaras registradas
        if (cameras.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF10B981))
                                .clickable { onNavigate("add_camera") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Agregar equipo",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Text(
                            text = "Agregue equipos para comenzar la vigilancia",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Detecta cámaras ONVIF en tu Wi-Fi o conéctalas por IP / RTSP sin suscripciones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = { onNavigate("add_camera") }) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir asistente de conexión")
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mis dispositivos (${cameras.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ver directo",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.clickable { onNavigate("live") }
                    )
                }
            }

            items(cameras, key = { it.id }) { cam ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate("live") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0EA5E9).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cam.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cam.host}:${cam.rtspPort}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Ver",
                                color = Color(0xFF10B981),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickIconTile(
    item: QuickActionItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = item.onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(item.tint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (item.showDot) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickEntryOverlayScreen(
    unreadAlerts: Int,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val allActions = listOf(
        QuickActionItem("Directo", Icons.Default.Videocam, Color(0xFF0EA5E9)) { onNavigate("live") },
        QuickActionItem("Alertas", Icons.Default.Notifications, Color(0xFF3B82F6), unreadAlerts > 0) { onNavigate("alerts") },
        QuickActionItem("Buscar IP", Icons.Default.Search, Color(0xFF06B6D4)) { onNavigate("add_camera") },
        QuickActionItem("Equipos", Icons.Default.Security, Color(0xFF2563EB)) { onNavigate("devices") },
        QuickActionItem("Grabaciones", Icons.Default.PhotoLibrary, Color(0xFF10B981)) { onNavigate("recordings") },
        QuickActionItem("Ajustes", Icons.Default.Settings, Color(0xFF6366F1)) { onNavigate("settings") },
        QuickActionItem("Agregar", Icons.Default.Add, Color(0xFF14B8A6)) { onNavigate("add_camera") },
        QuickActionItem("Escanear QR", Icons.Default.QrCodeScanner, Color(0xFF0284C7)) { onNavigate("add_camera") }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Entrada rápida",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(allActions) { item ->
                QuickIconTile(item = item, modifier = Modifier.fillMaxWidth())
            }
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
            label = { Text("Buscar por cámara o fecha (ej. 29/12/2026)") },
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
