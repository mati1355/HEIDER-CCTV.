package com.heider.cctv.core.onvif

data class DiscoveredCamera(
    val ipAddress: String,
    val onvifUrl: String,
    val name: String,
    val hardware: String,
    val openPorts: List<Int> = emptyList(),
    val isOnvif: Boolean = true
)

data class OnvifProfileInfo(
    val token: String,
    val name: String,
    val rtspUri: String,
    val hasPtz: Boolean,
    val videoSourceToken: String
)

data class OnvifDeviceCapabilities(
    val manufacturer: String,
    val model: String,
    val firmwareVersion: String,
    val serialNumber: String,
    val mediaServiceUrl: String,
    val ptzServiceUrl: String?,
    val imagingServiceUrl: String?,
    val eventsServiceUrl: String?,
    val supportsTwoWayAudio: Boolean,
    val profiles: List<OnvifProfileInfo>
)

data class ConnectionDiagnostic(
    val isReachable: Boolean,
    val rtspSupported: Boolean,
    val onvifSupported: Boolean,
    val title: String,
    val detail: String,
    val suggestedAction: String
)
