package com.pilgrimscan.feat.discovery.onvif

import com.pilgrimscan.feat.discovery.onvif.probe.OnvifProbeMessage
import org.junit.Assert.assertTrue
import org.junit.Test

class OnvifProbeMessageTest {
    @Test
    fun testProbeMessageContainsMandatoryHeadersAndBody() {
        val message = OnvifProbeMessage.create(messageId = "urn:uuid:12345678-1234-1234-1234-123456789abc")
        assertTrue(message.contains("<wsa:MessageID>urn:uuid:12345678-1234-1234-1234-123456789abc</wsa:MessageID>"))
        assertTrue(message.contains("<wsa:Action>http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</wsa:Action>"))
        assertTrue(message.contains("<d:Types>dn:NetworkVideoTransmitter</d:Types>"))
    }
}
