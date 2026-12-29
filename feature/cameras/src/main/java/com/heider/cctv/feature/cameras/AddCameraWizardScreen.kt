package com.heider.cctv.feature.cameras

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heider.cctv.core.database.CameraEntity
import com.heider.cctv.core.onvif.ConnectionDiagnostic
import com.heider.cctv.core.onvif.DiscoveredCamera
import com.heider.cctv.core.onvif.OnvifClient
import com.heider.cctv.core.onvif.OnvifDiscovery
import com.heider.cctv.core.onvif.RtspConnectionTester
import com.heider.cctv.core.security.KeystoreCryptoManager
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private enum class SetupTab(val label: String) {
    QR("Código QR"),
    WIFI_SCAN("Escáner Wi-Fi"),
    MANUAL("Manual / IP")
}

private data class LanDeviceResult(
    val ip: String,
    val openPorts: List<Int>
)

@Composable
fun AddCameraWizardScreen(
    cryptoManager: KeystoreCryptoManager,
    onSaveCamera: (CameraEntity) -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val discovery = remember { OnvifDiscovery() }
    val onvifClient = remember { OnvifClient() }
    val rtspTester = remember { RtspConnectionTester() }

    var activeTab by remember { mutableStateOf(SetupTab.QR) }

    // Estado QR Wi-Fi
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var qrMatrix by remember { mutableStateOf<Array<BooleanArray>?>(null) }

    // Estado escáner ONVIF y red Wi-Fi completa
    var scanningOnvif by remember { mutableStateOf(false) }
    var scanningLan by remember { mutableStateOf(false) }
    var lanProgress by remember { mutableIntStateOf(0) }
    var discoveredList by remember { mutableStateOf<List<DiscoveredCamera>>(emptyList()) }
    var lanDevices by remember { mutableStateOf<List<LanDeviceResult>>(emptyList()) }

    // Estado general y diagnóstico
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var diagnostic by remember { mutableStateOf<ConnectionDiagnostic?>(null) }
    var showDiagnosticHelper by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }

    // Datos de la cámara
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var remoteVpnHost by remember { mutableStateOf("") }
    var rtspPort by remember { mutableStateOf("554") }
    var onvifPort by remember { mutableStateOf("80") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mainStreamPath by remember { mutableStateOf("/stream1") }
    var subStreamPath by remember { mutableStateOf("") }
    var useTcp by remember { mutableStateOf(true) }

    var onvifServiceUrl by remember { mutableStateOf("") }
    var supportsOnvif by remember { mutableStateOf(false) }
    var supportsPtz by remember { mutableStateOf(false) }
    var supportsTwoWayAudio by remember { mutableStateOf(false) }
    var supportsNightMode by remember { mutableStateOf(false) }
    var ptzToken by remember { mutableStateOf("") }
    var videoSourceToken by remember { mutableStateOf("") }

    fun runFullLanScan() {
        if (scanningLan) return
        scanningLan = true
        lanProgress = 0
        lanDevices = emptyList()
        statusMessage = "Escaneando tu red Wi-Fi local en busca de cámaras..."
        scope.launch {
            val subnet = detectLocalSubnetPrefix()
            if (subnet == null) {
                scanningLan = false
                statusMessage = "Conecta tu celular a una red Wi-Fi local antes de escanear."
                return@launch
            }
            val found = scanLocalWifiSubnet(subnet) { done ->
                lanProgress = done
            }
            lanDevices = found
            scanningLan = false
            statusMessage = if (found.isEmpty()) {
                "No se encontraron cámaras con puertos abiertos en $subnet.1–254."
            } else {
                "Se encontraron ${found.size} equipo(s) en $subnet.x. Toca uno para cargarlo."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Agregar cámara",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "HEIDER CCTV • Conexión por código QR, escáner Wi-Fi automático o configuración manual ONVIF/RTSP.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Selector de modo de conexión
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SetupTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = {
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        // 1. MODO CÓDIGO QR
        if (activeTab == SetupTab.QR) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Conectar cámara con código QR",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Escribe tu red Wi-Fi de 2.4 GHz y contraseña para mostrar el código QR frente al lente de la cámara.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = wifiSsid,
                        onValueChange = { wifiSsid = it },
                        label = { Text("Nombre del Wi-Fi (2.4 GHz)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = wifiPassword,
                        onValueChange = { wifiPassword = it },
                        label = { Text("Contraseña del Wi-Fi") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = wifiSsid.isNotBlank(),
                        onClick = {
                            val payload = buildWifiQrPayload(wifiSsid.trim(), wifiPassword)
                            val matrix = encodeQrMatrix(payload)
                            qrMatrix = matrix
                            statusMessage = if (matrix != null) {
                                "QR generado. Sube el brillo al 100 % y coloca la pantalla a 15–20 cm del lente de la cámara."
                            } else {
                                "El nombre o la contraseña del Wi-Fi son demasiado largos para generar el QR."
                            }
                        }
                    ) {
                        Text("Generar código QR")
                    }

                    qrMatrix?.let { matrix ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.82f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                QrCodeCanvas(
                                    matrix = matrix,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = "Mantén el código quieto frente al lente hasta escuchar el pitido de confirmación.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = Color(0xFF94A3B8)
                            )
                            OutlinedButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    activeTab = SetupTab.WIFI_SCAN
                                    runFullLanScan()
                                }
                            ) {
                                Text("La cámara leyó el QR • Buscar en mi Wi-Fi")
                            }
                        }
                    }
                }
            }
        }

        // 2. MODO ESCÁNER WI-FI + ONVIF
        if (activeTab == SetupTab.WIFI_SCAN) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Búsqueda automática en tu Wi-Fi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = !scanningOnvif,
                            onClick = {
                                scanningOnvif = true
                                statusMessage = "Buscando cámaras ONVIF en la red Wi-Fi..."
                                scope.launch {
                                    val results = discovery.discoverOnvifDevices()
                                    discoveredList = results
                                    scanningOnvif = false
                                    statusMessage = if (results.isEmpty()) {
                                        "No respondieron cámaras ONVIF. Prueba el escáner completo de Wi-Fi."
                                    } else {
                                        "Se encontraron ${results.size} cámara(s) ONVIF."
                                    }
                                }
                            }
                        ) {
                            Text(if (scanningOnvif) "Buscando..." else "Buscar ONVIF", maxLines = 1)
                        }

                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            enabled = !scanningLan,
                            onClick = { runFullLanScan() }
                        ) {
                            Text(if (scanningLan) "$lanProgress/254" else "Escanear Wi-Fi", maxLines = 1)
                        }
                    }

                    if (scanningOnvif || scanningLan) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (scanningLan) {
                                    "Revisando IPs de la red ($lanProgress / 254)..."
                                } else {
                                    "Buscando dispositivos ONVIF..."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    discoveredList.forEach { cam ->
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                name = cam.name
                                host = cam.ipAddress
                                onvifServiceUrl = cam.onvifUrl
                                supportsOnvif = true
                                statusMessage = "Seleccionada: ${cam.name} (${cam.ipAddress})."
                            }
                        ) {
                            Text("ONVIF • ${cam.name} (${cam.ipAddress})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    lanDevices.forEach { device ->
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                host = device.ip
                                if (name.isBlank()) name = "Cámara ${device.ip}"
                                if (554 in device.openPorts) rtspPort = "554"
                                else if (8554 in device.openPorts) rtspPort = "8554"
                                if (8899 in device.openPorts) onvifPort = "8899"
                                else if (80 in device.openPorts) onvifPort = "80"
                                else if (8080 in device.openPorts) onvifPort = "8080"
                                statusMessage = "IP ${device.ip} cargada. Puertos abiertos: ${device.openPorts.joinToString(", ")}."
                            }
                        ) {
                            Text(
                                text = "${device.ip} • Puertos: ${device.openPorts.joinToString(", ")}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Tarjeta de diagnóstico (arreglada para no aplastar el botón)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Diagnóstico de red y puertos",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(onClick = { showDiagnosticHelper = !showDiagnosticHelper }) {
                        Text(
                            text = if (showDiagnosticHelper) "Ocultar" else "Diagnóstico",
                            maxLines = 1
                        )
                    }
                }
                if (showDiagnosticHelper) {
                    Text(
                        text = "Si tu cámara ya está conectada al Wi-Fi de 2.4 GHz, escribe su IP abajo (o búscala con el Escáner Wi-Fi) y pulsa el botón para comprobar si tiene puertos abiertos (554, 8554, 80, 8080, 8899).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = host.isNotBlank(),
                        onClick = {
                            scope.launch {
                                statusMessage = "Escaneando puertos abiertos en $host..."
                                val openPorts = discovery.probeHostPorts(host.trim())
                                statusMessage = if (openPorts.isEmpty()) {
                                    "Resultado para $host: ningún puerto RTSP/ONVIF abierto. El firmware de esta cámara bloquea el acceso local."
                                } else {
                                    "Puertos abiertos en $host: ${openPorts.joinToString(", ")}. Ya puedes probar RTSP u ONVIF."
                                }
                            }
                        }
                    ) {
                        Text("Escanear puertos de esta IP")
                    }
                }
            }
        }

        // 3. DATOS PRINCIPALES DE LA CÁMARA
        Text("Datos de conexión", fontWeight = FontWeight.SemiBold)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre de la cámara (ej. Entrada principal)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("Dirección IP local o URL RTSP (ej. 192.168.1.50)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Usuario (si aplica)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña (cifrada con Android Keystore)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Opciones avanzadas desplegables (limpia la vista y corrige el Switch cortado)
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showAdvancedOptions = !showAdvancedOptions }
        ) {
            Text(
                if (showAdvancedOptions) "Ocultar opciones avanzadas" else "Mostrar opciones avanzadas (Puertos, Rutas, VPN)"
            )
        }

        if (showAdvancedOptions) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rtspPort,
                            onValueChange = { rtspPort = it.filter { c -> c.isDigit() } },
                            label = { Text("Puerto RTSP") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = onvifPort,
                            onValueChange = { onvifPort = it.filter { c -> c.isDigit() } },
                            label = { Text("Puerto ONVIF") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = mainStreamPath,
                        onValueChange = { mainStreamPath = it },
                        label = { Text("Ruta de video principal (ej. /stream1)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = subStreamPath,
                        onValueChange = { subStreamPath = it },
                        label = { Text("Ruta secundaria / baja calidad (opcional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = remoteVpnHost,
                        onValueChange = { remoteVpnHost = it },
                        label = { Text("IP remota por VPN WireGuard/Tailscale (opcional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Forzar transporte RTSP sobre TCP (recomendado)",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(checked = useTcp, onCheckedChange = { useTcp = it })
                    }
                }
            }
        }

        // Botones de prueba
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                enabled = host.isNotBlank(),
                onClick = {
                    scope.launch {
                        statusMessage = "Probando conexión RTSP..."
                        diagnostic = rtspTester.testRtsp(
                            host = host.trim(),
                            port = rtspPort.toIntOrNull() ?: 554,
                            streamPath = mainStreamPath.ifBlank { "/stream1" }
                        )
                        statusMessage = null
                    }
                }
            ) {
                Text("Probar RTSP", maxLines = 1)
            }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                enabled = host.isNotBlank(),
                onClick = {
                    scope.launch {
                        val url = onvifServiceUrl.ifBlank {
                            "http://${host.trim()}:${onvifPort.toIntOrNull() ?: 80}/onvif/device_service"
                        }
                        statusMessage = "Consultando capacidades ONVIF..."
                        onvifClient.inspectDevice(url, username.trim(), password).fold(
                            onSuccess = { caps ->
                                supportsOnvif = true
                                onvifServiceUrl = url
                                supportsPtz = caps.ptzServiceUrl != null
                                supportsNightMode = caps.imagingServiceUrl != null
                                supportsTwoWayAudio = caps.supportsTwoWayAudio
                                val mainProfile = caps.profiles.firstOrNull()
                                val subProfile = caps.profiles.getOrNull(1)
                                if (mainProfile != null) {
                                    ptzToken = mainProfile.token
                                    videoSourceToken = mainProfile.videoSourceToken
                                    if (mainProfile.rtspUri.isNotBlank()) {
                                        host = mainProfile.rtspUri
                                    }
                                }
                                if (subProfile != null && subProfile.rtspUri.isNotBlank()) {
                                    subStreamPath = subProfile.rtspUri
                                }
                                statusMessage = "ONVIF verificado: ${caps.manufacturer} ${caps.model}. " +
                                    "PTZ=${if (supportsPtz) "Sí" else "No"}, " +
                                    "Audio 2 vías=${if (supportsTwoWayAudio) "Sí" else "No"}, " +
                                    "Modo nocturno=${if (supportsNightMode) "Sí" else "No"}."
                            },
                            onFailure = { err ->
                                statusMessage = "ONVIF no disponible o credenciales rechazadas: ${err.message}"
                            }
                        )
                    }
                }
            ) {
                Text("Detectar ONVIF", maxLines = 1)
            }
        }

        statusMessage?.let {
            Text(text = it, color = Color(0xFF38BDF8), style = MaterialTheme.typography.bodySmall)
        }

        diagnostic?.let { diag ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (diag.rtspSupported) Color(0xFF14532D) else Color(0xFF7F1D1D)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(diag.title, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(diag.detail, color = Color.White, style = MaterialTheme.typography.bodySmall)
                    Text(diag.suggestedAction, color = Color(0xFFE2E8F0), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Button(
                modifier = Modifier.weight(1f),
                enabled = host.isNotBlank(),
                onClick = {
                    val entity = CameraEntity(
                        name = name.ifBlank { "Cámara ${host.trim()}" },
                        host = host.trim(),
                        remoteVpnHost = remoteVpnHost.trim(),
                        rtspPort = rtspPort.toIntOrNull() ?: 554,
                        onvifPort = onvifPort.toIntOrNull() ?: 80,
                        username = username.trim(),
                        encryptedPassword = cryptoManager.encrypt(password),
                        mainStreamPath = mainStreamPath.ifBlank { "/stream1" },
                        subStreamPath = subStreamPath.trim(),
                        useTcp = useTcp,
                        onvifServiceUrl = onvifServiceUrl,
                        ptzProfileToken = ptzToken,
                        videoSourceToken = videoSourceToken,
                        supportsOnvif = supportsOnvif,
                        supportsPtz = supportsPtz,
                        supportsTwoWayAudio = supportsTwoWayAudio,
                        supportsNightMode = supportsNightMode,
                        supportsSubStream = subStreamPath.isNotBlank()
                    )
                    onSaveCamera(entity)
                }
            ) {
                Text("Guardar cámara")
            }
        }
    }
}

@Composable
private fun QrCodeCanvas(
    matrix: Array<BooleanArray>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = matrix.size
        if (count == 0) return@Canvas
        val quiet = 2
        val total = count + quiet * 2
        val cell = minOf(size.width, size.height) / total
        val offsetX = (size.width - cell * total) / 2f
        val offsetY = (size.height - cell * total) / 2f

        drawRect(color = Color.White, size = size)
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(offsetX + (c + quiet) * cell, offsetY + (r + quiet) * cell),
                        size = Size(cell + 0.5f, cell + 0.5f)
                    )
                }
            }
        }
    }
}

private fun buildWifiQrPayload(ssid: String, password: String): String {
    fun escape(s: String): String = s
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace(":", "\\:")
    val auth = if (password.isBlank()) "nopass" else "WPA"
    return "WIFI:T:$auth;S:${escape(ssid)};P:${escape(password)};;"
}

private suspend fun detectLocalSubnetPrefix(): String? = withContext(Dispatchers.IO) {
    try {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@withContext null
        while (interfaces.hasMoreElements()) {
            val iface = interfaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val ip = addr.hostAddress ?: continue
                    val parts = ip.split(".")
                    if (parts.size == 4 && (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172."))) {
                        return@withContext "${parts[0]}.${parts[1]}.${parts[2]}"
                    }
                }
            }
        }
    } catch (_: Exception) {
        return@withContext null
    }
    null
}

private suspend fun scanLocalWifiSubnet(
    subnetPrefix: String,
    onProgress: (Int) -> Unit
): List<LanDeviceResult> = withContext(Dispatchers.IO) {
    val portsToCheck = listOf(554, 8554, 80, 8080, 8899)
    val semaphore = Semaphore(24)
    val completed = AtomicInteger(0)

    coroutineScope {
        (1..254).map { hostNum ->
            async {
                semaphore.withPermit {
                    val ip = "$subnetPrefix.$hostNum"
                    val openPorts = mutableListOf<Int>()
                    for (port in portsToCheck) {
                        try {
                            Socket().use { socket ->
                                socket.connect(InetSocketAddress(ip, port), 160)
                                openPorts.add(port)
                            }
                        } catch (_: Exception) {
                            // Puerto cerrado o sin respuesta
                        }
                    }
                    val count = completed.incrementAndGet()
                    if (count % 8 == 0 || count == 254) {
                        withContext(Dispatchers.Main) { onProgress(count) }
                    }
                    if (openPorts.isNotEmpty()) LanDeviceResult(ip, openPorts) else null
                }
            }
        }.awaitAll().filterNotNull()
    }
}

// Generador estándar ISO/IEC 18004 de código QR (Versiones 1..5, modo Byte, ECC Nivel L, Máscara 0)
private fun encodeQrMatrix(text: String): Array<BooleanArray>? {
    val data = text.toByteArray(Charsets.UTF_8)
    val specs = listOf(
        Triple(1, 19, 7),
        Triple(2, 34, 10),
        Triple(3, 55, 15),
        Triple(4, 80, 20),
        Triple(5, 108, 26)
    )
    val spec = specs.firstOrNull { data.size <= it.second - 2 } ?: return null
    val version = spec.first
    val dataCodewords = spec.second
    val ecCodewords = spec.third
    val size = 17 + 4 * version

    val bits = mutableListOf<Boolean>()
    fun appendBits(value: Int, length: Int) {
        for (i in length - 1 downTo 0) {
            bits.add(((value shr i) and 1) == 1)
        }
    }

    // Modo Byte (0100) + longitud (8 bits) + datos
    appendBits(0b0100, 4)
    appendBits(data.size, 8)
    for (b in data) {
        appendBits(b.toInt() and 0xFF, 8)
    }

    val totalDataBits = dataCodewords * 8
    val terminatorLen = minOf(4, totalDataBits - bits.size)
    appendBits(0, terminatorLen)
    while (bits.size % 8 != 0) bits.add(false)

    var padToggle = true
    while (bits.size < totalDataBits) {
        appendBits(if (padToggle) 0xEC else 0x11, 8)
        padToggle = !padToggle
    }

    val dataBytes = IntArray(dataCodewords) { i ->
        var v = 0
        for (b in 0 until 8) {
            v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
        }
        v
    }

    val ecBytes = computeReedSolomon(dataBytes, ecCodewords)
    val allBits = BooleanArray((dataCodewords + ecCodewords) * 8)
    var idx = 0
    for (byteVal in dataBytes) {
        for (b in 7 downTo 0) allBits[idx++] = ((byteVal shr b) and 1) == 1
    }
    for (byteVal in ecBytes) {
        for (b in 7 downTo 0) allBits[idx++] = ((byteVal shr b) and 1) == 1
    }

    val modules = Array(size) { BooleanArray(size) }
    val isFunction = Array(size) { BooleanArray(size) }

    fun setFunction(r: Int, c: Int, dark: Boolean) {
        if (r in 0 until size && c in 0 until size) {
            modules[r][c] = dark
            isFunction[r][c] = true
        }
    }

    fun placeFinder(top: Int, left: Int) {
        for (dr in -1..7) {
            for (dc in -1..7) {
                val dark = dr in 0..6 && dc in 0..6 &&
                    (dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4))
                setFunction(top + dr, left + dc, dark)
            }
        }
    }

    placeFinder(0, 0)
    placeFinder(0, size - 7)
    placeFinder(size - 7, 0)

    for (i in 8 until size - 8) {
        setFunction(6, i, i % 2 == 0)
        setFunction(i, 6, i % 2 == 0)
    }

    if (version >= 2) {
        val center = size - 7
        for (dr in -2..2) {
            for (dc in -2..2) {
                setFunction(center + dr, center + dc, maxOf(abs(dr), abs(dc)) != 1)
            }
        }
    }

    // Módulo oscuro fijo
    setFunction(size - 8, 8, true)

    // Bits de formato para ECC Nivel L y Máscara 0 (0x77C4)
    val formatBits = 0x77C4
    fun fmtBit(pos: Int): Boolean = ((formatBits shr pos) and 1) == 1

    for (i in 0..5) setFunction(8, i, fmtBit(14 - i))
    setFunction(8, 7, fmtBit(8))
    setFunction(8, 8, fmtBit(7))
    setFunction(7, 8, fmtBit(6))
    for (i in 0..5) setFunction(5 - i, 8, fmtBit(5 - i))

    for (i in 0..6) setFunction(size - 1 - i, 8, fmtBit(14 - i))
    for (i in 0..7) setFunction(8, size - 8 + i, fmtBit(7 - i))

    // Colocar bits de datos con Máscara 0: (r + c) % 2 == 0
    var bitPos = 0
    var upward = true
    var right = size - 1
    while (right >= 1) {
        if (right == 6) right = 5
        for (step in 0 until size) {
            val r = if (upward) size - 1 - step else step
            for (dx in 0..1) {
                val c = right - dx
                if (!isFunction[r][c]) {
                    val bit = if (bitPos < allBits.size) allBits[bitPos++] else false
                    modules[r][c] = if ((r + c) % 2 == 0) !bit else bit
                }
            }
        }
        upward = !upward
        right -= 2
    }

    return modules
}

private fun gfMul(a: Int, b: Int): Int {
    var x = a
    var y = b
    var res = 0
    repeat(8) {
        if ((y and 1) != 0) res = res xor x
        val carry = (x and 0x80) != 0
        x = (x shl 1) and 0xFF
        if (carry) x = x xor 0x1D
        y = y shr 1
    }
    return res
}

private fun computeReedSolomon(data: IntArray, ecCount: Int): IntArray {
    var gen = intArrayOf(1)
    var root = 1
    repeat(ecCount) {
        val next = IntArray(gen.size + 1)
        for (i in gen.indices) {
            next[i] = next[i] xor gen[i]
            next[i + 1] = next[i + 1] xor gfMul(gen[i], root)
        }
        gen = next
        root = gfMul(root, 2)
    }

    val rem = IntArray(ecCount)
    for (b in data) {
        val factor = b xor rem[0]
        for (i in 0 until ecCount - 1) {
            rem[i] = rem[i + 1]
        }
        rem[ecCount - 1] = 0
        for (i in 0 until ecCount) {
            rem[i] = rem[i] xor gfMul(gen[i + 1], factor)
        }
    }
    return rem
}
