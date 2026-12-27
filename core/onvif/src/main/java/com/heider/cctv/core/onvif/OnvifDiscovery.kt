package com.heider.cctv.core.onvif

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.UUID

/**
 * Descubrimiento automático ONVIF WS-Discovery (UDP 239.255.255.250:3702)
 * y escaneo auxiliar de puertos CCTV en la red local.
 */
class OnvifDiscovery {

    suspend fun discoverOnvifDevices(timeoutMs: Int = 3500): List<DiscoveredCamera> =
        withContext(Dispatchers.IO) {
            val found = linkedMapOf<String, DiscoveredCamera>()
            val probeXml = buildProbeXml(UUID.randomUUID().toString())
            val probeBytes = probeXml.toByteArray(Charsets.UTF_8)

            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket()
                socket.broadcast = true
                socket.soTimeout = 700

                val multicastAddress = InetAddress.getByName("239.255.255.250")
                val packet = DatagramPacket(probeBytes, probeBytes.size, multicastAddress, 3702)
                socket.send(packet)

                val endTime = System.currentTimeMillis() + timeoutMs
                val buffer = ByteArray(8192)
                while (System.currentTimeMillis() < endTime) {
                    try {
                        val responsePacket = DatagramPacket(buffer, buffer.size)
                        socket.receive(responsePacket)
                        val xml = String(responsePacket.data, 0, responsePacket.length, Charsets.UTF_8)
                        val parsed = OnvifXmlParser.parseDiscoveryResponse(
                            xml = xml,
                            senderIp = responsePacket.address.hostAddress.orEmpty()
                        )
                        if (parsed != null) {
                            found[parsed.ipAddress] = parsed
                        }
                    } catch (_: SocketTimeoutException) {
                        // Continuar escuchando hasta completar el tiempo límite
                    }
                }
            } catch (_: Exception) {
                // Red sin multicast o sin Wi-Fi disponible
            } finally {
                socket?.close()
            }
            found.values.toList()
        }

    suspend fun probeHostPorts(host: String, ports: List<Int> = listOf(554, 8554, 80, 8000, 8080, 8899)): List<Int> =
        withContext(Dispatchers.IO) {
            val open = mutableListOf<Int>()
            for (port in ports) {
                try {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(host, port), 800)
                        open.add(port)
                    }
                } catch (_: Exception) {
                    // Puerto cerrado o inaccesible
                }
            }
            open
        }

    private fun buildProbeXml(messageId: String): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <e:Envelope xmlns:e="http://www.w3.org/2003/05/soap-envelope"
            xmlns:w="http://schemas.xmlsoap.org/ws/2004/08/addressing"
            xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery"
            xmlns:dn="http://www.onvif.org/ver10/network/wsdl">
            <e:Header>
                <w:MessageID>uuid:$messageId</w:MessageID>
                <w:To e:mustUnderstand="true">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To>
                <w:Action a:mustUnderstand="true" xmlns:a="http://schemas.xmlsoap.org/ws/2004/08/addressing">http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</w:Action>
            </e:Header>
            <e:Body>
                <d:Probe>
                    <d:Types>dn:NetworkVideoTransmitter</d:Types>
                </d:Probe>
            </e:Body>
        </e:Envelope>
    """.trimIndent()
}
