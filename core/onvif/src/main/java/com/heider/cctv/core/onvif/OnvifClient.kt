package com.heider.cctv.core.onvif

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Cliente SOAP ONVIF (Profile S y compatibilidad Profile T) con autenticación WS-Security UsernameToken.
 */
class OnvifClient {

    suspend fun inspectDevice(
        serviceUrl: String,
        username: String,
        password: String
    ): Result<OnvifDeviceCapabilities> = withContext(Dispatchers.IO) {
        runCatching {
            val infoResp = sendSoap(
                url = serviceUrl,
                username = username,
                password = password,
                body = "<tds:GetDeviceInformation xmlns:tds=\"http://www.onvif.org/ver10/device/wsdl\"/>"
            )
            val manufacturer = OnvifXmlParser.extractTagValue(infoResp, "Manufacturer") ?: "Desconocido"
            val model = OnvifXmlParser.extractTagValue(infoResp, "Model") ?: "Cámara ONVIF"
            val firmware = OnvifXmlParser.extractTagValue(infoResp, "FirmwareVersion") ?: ""
            val serial = OnvifXmlParser.extractTagValue(infoResp, "SerialNumber") ?: ""

            val capResp = sendSoap(
                url = serviceUrl,
                username = username,
                password = password,
                body = """
                    <tds:GetCapabilities xmlns:tds="http://www.onvif.org/ver10/device/wsdl">
                        <tds:Category>All</tds:Category>
                    </tds:GetCapabilities>
                """.trimIndent()
            )
            val mediaUrl = extractSectionXAddr(capResp, "Media") ?: serviceUrl
            val ptzUrl = extractSectionXAddr(capResp, "PTZ")
            val imagingUrl = extractSectionXAddr(capResp, "Imaging")
            val eventsUrl = extractSectionXAddr(capResp, "Events")

            val profilesResp = sendSoap(
                url = mediaUrl,
                username = username,
                password = password,
                body = "<trt:GetProfiles xmlns:trt=\"http://www.onvif.org/ver10/media/wsdl\"/>"
            )
            val supportsAudioBackchannel = profilesResp.contains("AudioOutputConfiguration", ignoreCase = true) ||
                profilesResp.contains("AudioDecoderConfiguration", ignoreCase = true)

            val rawProfiles = OnvifXmlParser.extractProfileTokens(profilesResp)
            val profiles = rawProfiles.map { (token, name) ->
                val uriResp = runCatching {
                    sendSoap(
                        url = mediaUrl,
                        username = username,
                        password = password,
                        body = """
                            <trt:GetStreamUri xmlns:trt="http://www.onvif.org/ver10/media/wsdl"
                                xmlns:tt="http://www.onvif.org/ver10/schema">
                                <trt:StreamSetup>
                                    <tt:Stream>RTP-Unicast</tt:Stream>
                                    <tt:Transport><tt:Protocol>RTSP</tt:Protocol></tt:Transport>
                                </trt:StreamSetup>
                                <trt:ProfileToken>$token</trt:ProfileToken>
                            </trt:GetStreamUri>
                        """.trimIndent()
                    )
                }.getOrDefault("")
                val rtspUri = OnvifXmlParser.extractTagValue(uriResp, "Uri").orEmpty()
                val sourceToken = OnvifXmlParser.extractTagValue(profilesResp, "SourceToken").orEmpty()
                OnvifProfileInfo(
                    token = token,
                    name = name,
                    rtspUri = rtspUri,
                    hasPtz = ptzUrl != null,
                    videoSourceToken = sourceToken
                )
            }

            OnvifDeviceCapabilities(
                manufacturer = manufacturer,
                model = model,
                firmwareVersion = firmware,
                serialNumber = serial,
                mediaServiceUrl = mediaUrl,
                ptzServiceUrl = ptzUrl,
                imagingServiceUrl = imagingUrl,
                eventsServiceUrl = eventsUrl,
                supportsTwoWayAudio = supportsAudioBackchannel,
                profiles = profiles
            )
        }
    }

    fun sendSoap(
        url: String,
        username: String,
        password: String,
        body: String
    ): String {
        val securityHeader = if (username.isNotBlank()) buildWsSecurityHeader(username, password) else ""
        val envelope = """
            <?xml version="1.0" encoding="UTF-8"?>
            <s:Envelope xmlns:s="http://www.w3.org/2003/05/soap-envelope">
                <s:Header>$securityHeader</s:Header>
                <s:Body>$body</s:Body>
            </s:Envelope>
        """.trimIndent()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5000
            readTimeout = 5000
            doOutput = true
            setRequestProperty("Content-Type", "application/soap+xml; charset=utf-8")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(envelope) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (conn.responseCode !in 200..299) {
            throw IllegalStateException("HTTP ${conn.responseCode}: $response")
        }
        return response
    }

    private fun extractSectionXAddr(xml: String, sectionName: String): String? {
        val sectionRegex = Regex("<(?:[a-zA-Z0-9_-]+:)?$sectionName\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?$sectionName>", RegexOption.DOT_MATCHES_ALL)
        val body = sectionRegex.find(xml)?.groupValues?.get(1) ?: return null
        return OnvifXmlParser.extractTagValue(body, "XAddr")
    }

    private fun buildWsSecurityHeader(username: String, password: String): String {
        val nonceBytes = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val created = sdf.format(Date())
        val sha1 = MessageDigest.getInstance("SHA-1")
        sha1.update(nonceBytes)
        sha1.update(created.toByteArray(Charsets.UTF_8))
        sha1.update(password.toByteArray(Charsets.UTF_8))
        val digest = Base64.getEncoder().encodeToString(sha1.digest())
        val nonceB64 = Base64.getEncoder().encodeToString(nonceBytes)

        return """
            <Security s:mustUnderstand="1" xmlns="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd">
                <UsernameToken>
                    <Username>$username</Username>
                    <Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest">$digest</Password>
                    <Nonce EncodingType="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary">$nonceB64</Nonce>
                    <Created xmlns="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd">$created</Created>
                </UsernameToken>
            </Security>
        """.trimIndent()
    }
}
