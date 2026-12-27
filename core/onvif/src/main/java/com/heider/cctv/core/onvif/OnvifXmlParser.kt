package com.heider.cctv.core.onvif

import java.net.URLDecoder

object OnvifXmlParser {

    fun parseDiscoveryResponse(xml: String, senderIp: String): DiscoveredCamera? {
        val xAddrs = extractTagValue(xml, "XAddrs") ?: return null
        val firstUrl = xAddrs.trim().split(Regex("\\s+")).firstOrNull { it.startsWith("http") }
            ?: return null
        val scopes = extractTagValue(xml, "Scopes").orEmpty()
        val nameScope = Regex("onvif://www\\.onvif\\.org/name/([^\\s]+)").find(scopes)?.groupValues?.get(1)
        val hwScope = Regex("onvif://www\\.onvif\\.org/hardware/([^\\s]+)").find(scopes)?.groupValues?.get(1)

        val decodedName = nameScope?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            ?: "Cámara ONVIF ($senderIp)"
        val decodedHw = hwScope?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            ?: "Dispositivo ONVIF"

        return DiscoveredCamera(
            ipAddress = senderIp,
            onvifUrl = firstUrl,
            name = decodedName,
            hardware = decodedHw,
            isOnvif = true
        )
    }

    fun extractTagValue(xml: String, localTagName: String): String? {
        val pattern = Regex("<(?:[a-zA-Z0-9_-]+:)?$localTagName\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?$localTagName>", RegexOption.DOT_MATCHES_ALL)
        return pattern.find(xml)?.groupValues?.get(1)?.trim()
    }

    fun extractProfileTokens(xml: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        val profileRegex = Regex("<(?:[a-zA-Z0-9_-]+:)?Profiles\\b[^>]*token=\"([^\"]+)\"[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?Profiles>", RegexOption.DOT_MATCHES_ALL)
        for (match in profileRegex.findAll(xml)) {
            val token = match.groupValues[1]
            val body = match.groupValues[2]
            val name = extractTagValue(body, "Name") ?: token
            results.add(token to name)
        }
        return results
    }
}
