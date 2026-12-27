package com.heider.cctv.feature.cameras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.heider.cctv.core.database.CameraEntity
import com.heider.cctv.core.onvif.ConnectionDiagnostic
import com.heider.cctv.core.onvif.DiscoveredCamera
import com.heider.cctv.core.onvif.OnvifClient
import com.heider.cctv.core.onvif.OnvifDiscovery
import com.heider.cctv.core.onvif.RtspConnectionTester
import com.heider.cctv.core.security.KeystoreCryptoManager
import kotlinx.coroutines.launch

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

    var scanning by remember { mutableStateOf(false) }
    var discoveredList by remember { mutableStateOf<List<DiscoveredCamera>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var diagnostic by remember { mutableStateOf<ConnectionDiagnostic?>(null) }
    var showZiiCamHelper by remember { mutableStateOf(false) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Asistente para agregar cámara",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Compatible con cámaras Wi-Fi, IP, cableadas, DVR y NVR con estándares abiertos ONVIF / RTSP.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Búsqueda automática en la red local (ONVIF)", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        enabled = !scanning,
                        onClick = {
                            scanning = true
                            statusMessage = "Buscando cámaras ONVIF en la red Wi-Fi..."
                            scope.launch {
                                val results = discovery.discoverOnvifDevices()
                                discoveredList = results
                                scanning = false
                                statusMessage = if (results.isEmpty()) {
                                    "No se detectaron cámaras ONVIF automáticamente. Puedes configurarla manualmente abajo."
                                } else {
                                    "Se encontraron ${results.size} dispositivo(s) ONVIF."
                                }
                            }
                        }
                    ) {
                        Text(if (scanning) "Buscando..." else "Buscar cámaras")
                    }
                    if (scanning) {
                        CircularProgressIndicator(modifier = Modifier.height(24.dp))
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
                            statusMessage = "Seleccionada: ${cam.name} (${cam.ipAddress}). Ingresa credenciales y pulsa 'Detectar ONVIF'."
                        }
                    ) {
                        Text("${cam.name} • ${cam.ipAddress}")
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Asistente HX-G0008F-S2 / ZiiCam", fontWeight = FontWeight.SemiBold, color = Color(0xFF38BDF8))
                    OutlinedButton(onClick = { showZiiCamHelper = !showZiiCamHelper }) {
                        Text(if (showZiiCamHelper) "Ocultar" else "Ver diagnóstico")
                    }
                }
                if (showZiiCamHelper) {
                    Text(
                        text = "Las cámaras que operan con ZiiCam suelen utilizar protocolo P2P cerrado en la nube y desactivan ONVIF/RTSP de fábrica. " +
                            "Para verificar si tu unidad HX-G0008F-S2 expone puertos abiertos:\n" +
                            "1. Busca la IP local de la cámara en tu router Wi-Fi.\n" +
                            "2. Escribe esa IP abajo y pulsa 'Escanear puertos de esta IP'.\n" +
                            "3. Si aparecen los puertos 554, 8554, 80 u 8899 abiertos, podrás conectarla por RTSP/ONVIF usando las credenciales reales de tu equipo.\n" +
                            "4. Si todos los puertos están cerrados, el firmware del fabricante bloquea el acceso a apps de terceros.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        enabled = host.isNotBlank(),
                        onClick = {
                            scope.launch {
                                statusMessage = "Escaneando puertos abiertos en $host..."
                                val openPorts = discovery.probeHostPorts(host.trim())
                                statusMessage = if (openPorts.isEmpty()) {
                                    "Resultado para $host: ningún puerto RTSP/ONVIF abierto. Este firmware bloquea el acceso estándar local (solo P2P propietario)."
                                } else {
                                    "Puertos abiertos detectados en $host: ${openPorts.joinToString(", ")}. Configura la ruta RTSP o prueba ONVIF."
                                }
                            }
                        }
                    ) {
                        Text("Escanear puertos de esta IP")
                    }
                }
            }
        }

        Text("2. Configuración de conexión", fontWeight = FontWeight.SemiBold)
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
            value = username,
            onValueChange = { username = it },
            label = { Text("Usuario (si aplica)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña (se cifrará con Android Keystore)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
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
            label = { Text("Ruta de video secundaria / baja calidad (opcional)") },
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Forzar transporte RTSP sobre TCP (recomendado)")
            Switch(checked = useTcp, onCheckedChange = { useTcp = it })
        }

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
                Text("Probar RTSP")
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
                Text("Detectar ONVIF")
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

        Spacer(modifier = Modifier.height(8.dp))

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
