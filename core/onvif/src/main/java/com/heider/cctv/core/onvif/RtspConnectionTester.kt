package com.heider.cctv.core.onvif

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Prueba real de conectividad TCP y negociación RTSP DESCRIBE
 * para diagnosticar con claridad por qué una cámara conecta o no es compatible.
 */
class RtspConnectionTester {

    suspend fun testRtsp(
        host: String,
        port: Int,
        streamPath: String
    ): ConnectionDiagnostic = withContext(Dispatchers.IO) {
        val cleanPath = if (streamPath.startsWith("/")) streamPath else "/$streamPath"
        val rtspUrl = "rtsp://$host:$port$cleanPath"

        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 3500)
                socket.soTimeout = 3500

                val writer = OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))

                val request = "DESCRIBE $rtspUrl RTSP/1.0\r\nCSeq: 1\r\nAccept: application/sdp\r\nUser-Agent: HEIDER-CCTV/1.0\r\n\r\n"
                writer.write(request)
                writer.flush()

                val statusLine = reader.readLine().orEmpty()
                return@withContext when {
                    statusLine.contains("200") -> ConnectionDiagnostic(
                        isReachable = true,
                        rtspSupported = true,
                        onvifSupported = false,
                        title = "Conexión RTSP verificada",
                        detail = "La cámara respondió correctamente en $rtspUrl ($statusLine).",
                        suggestedAction = "Puedes guardar la cámara y abrir la vista en directo."
                    )
                    statusLine.contains("401") -> ConnectionDiagnostic(
                        isReachable = true,
                        rtspSupported = true,
                        onvifSupported = false,
                        title = "RTSP activo (requiere credenciales)",
                        detail = "El servidor RTSP responde y solicita usuario y contraseña ($statusLine).",
                        suggestedAction = "Verifica que el usuario y la contraseña ingresados sean exactos."
                    )
                    statusLine.contains("404") -> ConnectionDiagnostic(
                        isReachable = true,
                        rtspSupported = true,
                        onvifSupported = false,
                        title = "Puerto RTSP abierto, pero ruta incorrecta",
                        detail = "La cámara respondió 404 Not Found para la ruta '$cleanPath'.",
                        suggestedAction = "Prueba otra ruta RTSP del fabricante o usa el descubrimiento ONVIF."
                    )
                    else -> ConnectionDiagnostic(
                        isReachable = true,
                        rtspSupported = false,
                        onvifSupported = false,
                        title = "Respuesta no estándar del dispositivo",
                        detail = "Respuesta recibida: ${statusLine.ifBlank { "sin respuesta RTSP" }}.",
                        suggestedAction = "Confirma que el equipo tenga habilitado RTSP/ONVIF en su configuración."
                    )
                }
            }
        } catch (_: Exception) {
            ConnectionDiagnostic(
                isReachable = false,
                rtspSupported = false,
                onvifSupported = false,
                title = "No se pudo conectar al puerto RTSP ($port)",
                detail = "El equipo en $host:$port no respondió o tiene el puerto RTSP cerrado.",
                suggestedAction = "Verifica que estés en la misma red Wi-Fi. Si es una cámara cerrada de nube P2P (como muchos modelos ZiiCam/Tuya sin ONVIF), el fabricante bloquea el acceso RTSP local."
            )
        }
    }
}
