package com.heider.cctv.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.heider.cctv.core.database.AppSettingsEntity
import com.heider.cctv.core.remoteaccess.NetworkSecurityStatus
import com.heider.cctv.core.security.PasswordHasher

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    networkStatus: NetworkSecurityStatus,
    biometricAvailable: Boolean,
    onUpdateSettings: (AppSettingsEntity) -> Unit,
    onSelectStorageFolder: () -> Unit
) {
    var newPin by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Configuración y Seguridad", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Seguridad de acceso", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bloquear app con contraseña")
                    Switch(
                        checked = settings.lockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && settings.passwordHash.isBlank()) {
                                pinFeedback = "Define primero una contraseña abajo para activar el bloqueo."
                            } else {
                                onUpdateSettings(settings.copy(lockEnabled = enabled))
                            }
                        }
                    )
                }

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it },
                    label = { Text("Nueva contraseña / PIN de acceso") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    enabled = newPin.length >= 4,
                    onClick = {
                        val hashed = PasswordHasher.hashPassword(newPin)
                        onUpdateSettings(settings.copy(passwordHash = hashed, lockEnabled = true))
                        newPin = ""
                        pinFeedback = "Contraseña guardada con cifrado PBKDF2 y bloqueo activado."
                    }
                ) {
                    Text("Guardar contraseña de seguridad")
                }
                pinFeedback?.let {
                    Text(it, color = Color(0xFF38BDF8), style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (biometricAvailable) "Desbloqueo biométrico (huella/rostro)" else "Biometría no disponible en este teléfono")
                    Switch(
                        enabled = biometricAvailable && settings.lockEnabled,
                        checked = settings.biometricEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(biometricEnabled = it)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bloquear capturas de pantalla no autorizadas")
                    Switch(
                        checked = settings.blockScreenshots,
                        onCheckedChange = { onUpdateSettings(settings.copy(blockScreenshots = it)) }
                    )
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Detección de movimiento y alertas", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Activar notificaciones de alerta")
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(notificationsEnabled = it)) }
                    )
                }
                Text("Sensibilidad global: ${settings.globalMotionSensitivity}%")
                Slider(
                    value = settings.globalMotionSensitivity.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(globalMotionSensitivity = it.toInt())) },
                    valueRange = 10f..100f
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Almacenamiento local de grabaciones", fontWeight = FontWeight.Bold)
                Text(
                    text = if (settings.storageDirectoryUri.isBlank()) {
                        "Ubicación actual: Almacenamiento interno privado de HEIDER CCTV"
                    } else {
                        "Ubicación personalizada: ${settings.storageDirectoryUri}"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = onSelectStorageFolder) {
                    Text("Seleccionar carpeta de almacenamiento")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sobrescribir grabaciones antiguas automáticamente")
                    Switch(
                        checked = settings.autoDeleteOldest,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoDeleteOldest = it)) }
                    )
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Acceso remoto seguro (100% gratuito)", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                Text(
                    text = "Estado actual: ${networkStatus.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
                Text(
                    text = "Por seguridad informática, HEIDER CCTV NO recomienda exponer puertos de cámaras directamente a Internet ni requiere pagar nube.\n\n" +
                        "Métodos gratuitos recomendados:\n" +
                        "• WireGuard VPN (en tu router o mini-PC en casa): tráfico cifrado extremo a extremo, velocidad nativa y sin intermediarios.\n" +
                        "• Tailscale (plan personal gratuito): instala Tailscale en un equipo/router en tu red local como Subnet Router y activa la app Tailscale en tu Android.\n\n" +
                        "Limitación técnica: requiere un equipo o router compatible encendido en la red donde están las cámaras.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
            }
        }

        Text(
            text = "HEIDER CCTV v1.0.0 • 100% Gratuito, sin pagos ni publicidad • Propietario: Haider Herrera",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
