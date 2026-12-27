package com.heider.cctv.core.remoteaccess

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

data class NetworkSecurityStatus(
    val isWifiConnected: Boolean,
    val isCellularConnected: Boolean,
    val isVpnActive: Boolean,
    val summary: String
)

/**
 * Verificación de estado de red y túnel VPN seguro (WireGuard / Tailscale)
 * para ver cámaras fuera de casa sin abrir puertos ni pagar nube.
 */
class RemoteAccessMonitor(private val context: Context) {

    fun checkStatus(): NetworkSecurityStatus {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNetwork)

        val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true

        val summary = when {
            vpn -> "Túnel VPN activo: puedes ver tus cámaras de forma cifrada desde cualquier lugar."
            wifi -> "Conectado a Wi-Fi local: acceso directo sin servidores externos."
            cellular -> "Usando datos móviles sin VPN: activa WireGuard o Tailscale para ver tus cámaras locales de forma segura."
            else -> "Sin conexión de red activa."
        }
        return NetworkSecurityStatus(wifi, cellular, vpn, summary)
    }
}
