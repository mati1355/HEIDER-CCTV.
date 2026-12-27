package com.heider.cctv.core.ptz

import com.heider.cctv.core.onvif.OnvifClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PtzDirection(val pan: Float, val tilt: Float, val zoom: Float) {
    LEFT(-0.5f, 0f, 0f),
    RIGHT(0.5f, 0f, 0f),
    UP(0f, 0.5f, 0f),
    DOWN(0f, -0.5f, 0f),
    ZOOM_IN(0f, 0f, 0.5f),
    ZOOM_OUT(0f, 0f, -0.5f)
}

enum class NightModeOption(val onvifValue: String, val label: String) {
    AUTO("AUTO", "Automático"),
    ON("ON", "Día (IR desactivado)"),
    OFF("OFF", "Nocturno (IR activo)")
}

/**
 * Control real PTZ y modo nocturno (IR-Cut) vía ONVIF SOAP.
 */
class OnvifPtzController(
    private val onvifClient: OnvifClient = OnvifClient()
) {
    suspend fun move(
        ptzServiceUrl: String,
        profileToken: String,
        username: String,
        password: String,
        direction: PtzDirection
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = """
                <tptz:ContinuousMove xmlns:tptz="http://www.onvif.org/ver20/ptz/wsdl"
                    xmlns:tt="http://www.onvif.org/ver10/schema">
                    <tptz:ProfileToken>$profileToken</tptz:ProfileToken>
                    <tptz:Velocity>
                        <tt:PanTilt x="${direction.pan}" y="${direction.tilt}"/>
                        <tt:Zoom x="${direction.zoom}"/>
                    </tptz:Velocity>
                </tptz:ContinuousMove>
            """.trimIndent()
            onvifClient.sendSoap(ptzServiceUrl, username, password, body)
            Unit
        }
    }

    suspend fun stop(
        ptzServiceUrl: String,
        profileToken: String,
        username: String,
        password: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = """
                <tptz:Stop xmlns:tptz="http://www.onvif.org/ver20/ptz/wsdl">
                    <tptz:ProfileToken>$profileToken</tptz:ProfileToken>
                    <tptz:PanTilt>true</tptz:PanTilt>
                    <tptz:Zoom>true</tptz:Zoom>
                </tptz:Stop>
            """.trimIndent()
            onvifClient.sendSoap(ptzServiceUrl, username, password, body)
            Unit
        }
    }

    suspend fun setNightMode(
        imagingServiceUrl: String,
        videoSourceToken: String,
        username: String,
        password: String,
        mode: NightModeOption
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = """
                <timg:SetImagingSettings xmlns:timg="http://www.onvif.org/ver20/imaging/wsdl"
                    xmlns:tt="http://www.onvif.org/ver10/schema">
                    <timg:VideoSourceToken>$videoSourceToken</timg:VideoSourceToken>
                    <timg:ImagingSettings>
                        <tt:IrCutFilter>${mode.onvifValue}</tt:IrCutFilter>
                    </timg:ImagingSettings>
                    <timg:ForcePersistence>true</timg:ForcePersistence>
                </timg:SetImagingSettings>
            """.trimIndent()
            onvifClient.sendSoap(imagingServiceUrl, username, password, body)
            Unit
        }
    }
}
