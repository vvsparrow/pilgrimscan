package com.pilgrimscan.feat.discovery.onvif

import com.pilgrimscan.feat.discovery.onvif.parser.OnvifProbeMatchesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class OnvifProbeMatchesParserTest {
    private val sampleResponse =
        """
        <?xml version="1.0" encoding="utf-8"?>
        <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://www.w3.org/2003/05/soap-envelope"
                           xmlns:wsa="http://schemas.xmlsoap.org/ws/2004/08/addressing"
                           xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery"
                           xmlns:dn="http://www.onvif.org/ver10/network/wsdl">
            <SOAP-ENV:Header>
                <wsa:RelatesTo>urn:uuid:12345678-1234-1234-1234-123456789abc</wsa:RelatesTo>
                <wsa:Action>http://schemas.xmlsoap.org/ws/2005/04/discovery/ProbeMatches</wsa:Action>
            </SOAP-ENV:Header>
            <SOAP-ENV:Body>
                <d:ProbeMatches>
                    <d:ProbeMatch>
                        <wsa:EndpointReference>
                            <wsa:Address>urn:uuid:48494b56-3030-4443-3230-00408c112233</wsa:Address>
                        </wsa:EndpointReference>
                        <d:Types>dn:NetworkVideoTransmitter tds:Device</d:Types>
                        <d:Scopes>
                            onvif://www.onvif.org/type/video_encoder
                            onvif://www.onvif.org/type/audio_encoder
                            onvif://www.onvif.org/hardware/DS-2CD2043G0-I
                            onvif://www.onvif.org/name/HIKVISION_CAMERA
                        </d:Scopes>
                        <d:XAddrs>http://192.168.1.64:80/onvif/device_service</d:XAddrs>
                    </d:ProbeMatch>
                </d:ProbeMatches>
            </SOAP-ENV:Body>
        </SOAP-ENV:Envelope>
        """.trimIndent()

    @Test
    fun testParseProbeMatchesExtractsDeviceMetadata() {
        val parser = OnvifProbeMatchesParser()
        val devices = parser.parse(sampleResponse)

        assertEquals(1, devices.size)
        val device = devices.first()

        assertEquals("urn:uuid:48494b56-3030-4443-3230-00408c112233", device.endpointReference)
        assertEquals("http://192.168.1.64:80/onvif/device_service", device.serviceUrl)
        assertEquals("192.168.1.64", device.ipAddress)
        assertEquals(80, device.port)
        assertEquals("DS-2CD2043G0-I", device.hardware)
        assertEquals("HIKVISION CAMERA", device.name)
        assertNotNull(device.types)
    }
}
