package com.heider.cctv.core.rtspplayer

import java.net.URLEncoder

object RtspUrlBuilder {

    fun build(
        host: String,
        port: Int,
        streamPath: String,
        username: String = "",
        password: String = ""
    ): String {
        val cleanHost = host.trim()
        if (cleanHost.startsWith("rtsp://", ignoreCase = true)) {
            return injectCredentialsIfNeeded(cleanHost, username, password)
        }
        val cleanPath = if (streamPath.startsWith("/")) streamPath else "/$streamPath"
        val auth = if (username.isNotBlank()) {
            val u = URLEncoder.encode(username, "UTF-8")
            val p = URLEncoder.encode(password, "UTF-8")
            "$u:$p@"
        } else {
            ""
        }
        return "rtsp://$auth$cleanHost:$port$cleanPath"
    }

    private fun injectCredentialsIfNeeded(url: String, username: String, password: String): String {
        if (username.isBlank() || url.contains("@")) return url
        val u = URLEncoder.encode(username, "UTF-8")
        val p = URLEncoder.encode(password, "UTF-8")
        return url.replaceFirst("rtsp://", "rtsp://$u:$p@", ignoreCase = true)
    }
}
