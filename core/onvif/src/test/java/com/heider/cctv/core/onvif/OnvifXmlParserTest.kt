package com.heider.cctv.core.onvif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class OnvifXmlParserTest {
    @Test
    fun parseDiscoveryResponse_extractsCameraInfo() {
        val sampleXml = """
            <d:ProbeMatch>
                <d:Scopes>onvif://www.onvif.org/name/Camara%20Entrada onvif://www.onvif.org/hardware/IPC-200</d:Scopes>
                <d:XAddrs>http://192.168.1.50:80/onvif/device_service</d:XAddrs>
            </d:ProbeMatch>
        """.trimIndent()

        val result = OnvifXmlParser.parseDiscoveryResponse(sampleXml, "192.168.1.50")
        assertNotNull(result)
        assertEquals("192.168.1.50", result?.ipAddress)
        assertEquals("Camara Entrada", result?.name)
        assertEquals("IPC-200", result?.hardware)
        assertEquals("http://192.168.1.50:80/onvif/device_service", result?.onvifUrl)
    }
}
