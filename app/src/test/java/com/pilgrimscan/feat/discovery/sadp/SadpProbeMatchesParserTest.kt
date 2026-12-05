package com.pilgrimscan.feat.discovery.sadp

import com.pilgrimscan.feat.discovery.sadp.parser.SadpProbeMatchesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SadpProbeMatchesParserTest {
    private val activatedSample =
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <ProbeMatch>
            <Uuid>FC25924E-AFE2-49E6-ACC9-F84A6859054D</Uuid>
            <Types>inquiry</Types>
            <DeviceType>38930</DeviceType>
            <DeviceDescription>DS-2CD2432F-IW</DeviceDescription>
            <DeviceSN>DS-2CD2432F-IW20150126CCCH502126167</DeviceSN>
            <CommandPort>8000</CommandPort>
            <HttpPort>80</HttpPort>
            <MAC>c0-56-e3-fe-42-92</MAC>
            <IPv4Address>10.1.1.251</IPv4Address>
            <IPv4SubnetMask>255.255.255.0</IPv4SubnetMask>
            <IPv4Gateway>10.1.1.1</IPv4Gateway>
            <SoftwareVersion>V5.2.5build 141201</SoftwareVersion>
            <Activated>true</Activated>
        </ProbeMatch>
        """.trimIndent()

    private val inactiveSample =
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <ProbeMatch>
            <DeviceDescription>DS-2CD2043G0-I</DeviceDescription>
            <DeviceSN>DS-2CD2043G0-I20210202AAWR123456789</DeviceSN>
            <CommandPort>8000</CommandPort>
            <HttpPort>80</HttpPort>
            <MAC>44:19:b6:aa:bb:cc</MAC>
            <IPv4Address>192.0.0.64</IPv4Address>
            <IPv4SubnetMask>255.255.255.0</IPv4SubnetMask>
            <IPv4Gateway>192.0.0.1</IPv4Gateway>
            <SoftwareVersion>V5.5.801build 211105</SoftwareVersion>
            <Activated>false</Activated>
        </ProbeMatch>
        """.trimIndent()

    @Test
    fun testParseActivatedHikvisionCamera() {
        val parser = SadpProbeMatchesParser()
        val device = parser.parse(activatedSample)

        assertNotNull(device)
        assertEquals("C0:56:E3:FE:42:92", device?.macAddress)
        assertEquals("10.1.1.251", device?.ipAddress)
        assertEquals("DS-2CD2432F-IW", device?.deviceModel)
        assertEquals(80, device?.httpPort)
        assertEquals(8000, device?.commandPort)
        assertEquals(true, device?.isActivated)
    }

    @Test
    fun testParseInactivatedHikvisionCameraWithAlienSubnet() {
        val parser = SadpProbeMatchesParser()
        val device = parser.parse(inactiveSample)

        assertNotNull(device)
        assertEquals("44:19:B6:AA:BB:CC", device?.macAddress)
        assertEquals("192.0.0.64", device?.ipAddress)
        assertEquals("DS-2CD2043G0-I", device?.deviceModel)
        assertFalse(device!!.isActivated)
    }

    @Test
    fun testInvalidPayloadReturnsNull() {
        val parser = SadpProbeMatchesParser()
        val result = parser.parse("INVALID_NON_XML_DATA")
        assertNull(result)
    }
}
