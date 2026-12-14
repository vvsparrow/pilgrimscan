package com.pilgrimscan.feat.discovery.onvif

import com.pilgrimscan.feat.discovery.onvif.parser.OnvifProbeMatchesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnvifProbeMatchesParserTest {
    private val hikvisionResponse =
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
                            onvif://www.onvif.org/hardware/DS-2CD2043G0-I
                            onvif://www.onvif.org/name/HIKVISION_CAMERA
                            onvif://www.onvif.org/mac/48:ea:63:11:22:33
                        </d:Scopes>
                        <d:XAddrs>http://192.168.1.64:80/onvif/device_service</d:XAddrs>
                    </d:ProbeMatch>
                </d:ProbeMatches>
            </SOAP-ENV:Body>
        </SOAP-ENV:Envelope>
        """.trimIndent()

    private val tapoResponse =
        """
        <?xml version="1.0" encoding="utf-8"?>
        <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://www.w3.org/2003/05/soap-envelope"
                           xmlns:wsa="http://schemas.xmlsoap.org/ws/2004/08/addressing"
                           xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery">
            <SOAP-ENV:Header>
                <wsa:RelatesTo>urn:uuid:tapo-c310-uuid</wsa:RelatesTo>
                <wsa:Action>http://schemas.xmlsoap.org/ws/2005/04/discovery/ProbeMatches</wsa:Action>
            </SOAP-ENV:Header>
            <SOAP-ENV:Body>
                <d:ProbeMatches>
                    <d:ProbeMatch>
                        <wsa:EndpointReference>
                            <wsa:Address>uuid:3fa1fe68-b915-4053-a3e1-5c628b6f9831</wsa:Address>
                        </wsa:EndpointReference>
                        <d:Types>tdn:NetworkVideoTransmitter</d:Types>
                        <d:Scopes>
                            onvif://www.onvif.org/name/Tapo%20C310
                            onvif://www.onvif.org/hardware/C310
                            onvif://www.onvif.org/Profile/Streaming
                            onvif://www.onvif.org/type/Network_Video_Transmitter
                        </d:Scopes>
                        <d:XAddrs>http://192.168.1.123:2020/onvif/device_service</d:XAddrs>
                    </d:ProbeMatch>
                </d:ProbeMatches>
            </SOAP-ENV:Body>
        </SOAP-ENV:Envelope>
        """.trimIndent()

    private val routerResponse =
        """
        <?xml version="1.0" encoding="utf-8"?>
        <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://www.w3.org/2003/05/soap-envelope"
                           xmlns:wsa="http://schemas.xmlsoap.org/ws/2004/08/addressing"
                           xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery">
            <SOAP-ENV:Header>
                <wsa:Action>http://schemas.xmlsoap.org/ws/2005/04/discovery/ProbeMatches</wsa:Action>
            </SOAP-ENV:Header>
            <SOAP-ENV:Body>
                <d:ProbeMatches>
                    <d:ProbeMatch>
                        <wsa:EndpointReference>
                            <wsa:Address>uuid:router-fake-uuid</wsa:Address>
                        </wsa:EndpointReference>
                        <d:Types>wsdp:Device</d:Types>
                        <d:Scopes>some-domain</d:Scopes>
                        <d:XAddrs>http://192.168.1.1:5357/RootDesc.xml</d:XAddrs>
                    </d:ProbeMatch>
                </d:ProbeMatches>
            </SOAP-ENV:Body>
        </SOAP-ENV:Envelope>
        """.trimIndent()

    @Test
    fun testParseProbeMatchesExtractsDeviceMetadata() {
        val parser = OnvifProbeMatchesParser()
        val devices = parser.parse(hikvisionResponse)

        assertEquals(1, devices.size)
        val device = devices.first()
        assertEquals("urn:uuid:48494b56-3030-4443-3230-00408c112233", device.endpointReference)
        assertEquals("http://192.168.1.64:80/onvif/device_service", device.serviceUrl)
        assertEquals("192.168.1.64", device.ipAddress)
        assertEquals(80, device.port)
        assertEquals("DS-2CD2043G0-I", device.hardware)
        assertEquals("HIKVISION CAMERA", device.name)
        assertEquals("48:ea:63:11:22:33", device.macAddress)
    }

    @Test
    fun testParseProbeMatchesSupportsTapoC310() {
        val parser = OnvifProbeMatchesParser()
        val devices = parser.parse(tapoResponse)

        assertEquals(1, devices.size)
        val device = devices.first()
        assertEquals("uuid:3fa1fe68-b915-4053-a3e1-5c628b6f9831", device.endpointReference)
        assertEquals("http://192.168.1.123:2020/onvif/device_service", device.serviceUrl)
        assertEquals("192.168.1.123", device.ipAddress)
        assertEquals(2020, device.port)
        assertEquals("C310", device.hardware)
        assertEquals("Tapo C310", device.name)
    }

    @Test
    fun testParseProbeMatchesRejectsRoutersAndPrinters() {
        val parser = OnvifProbeMatchesParser()
        val devices = parser.parse(routerResponse)
        assertTrue(devices.isEmpty())
    }
}
