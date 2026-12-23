package com.pilgrimscan.feat.provision.codec

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnvifMediaProfileCodecTest {
    @Test
    fun testParseVideoEncoderConfigPreservesTokenAndFields() {
        val soapResponse =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://www.w3.org/2003/05/soap-envelope" xmlns:trt="http://www.onvif.org/ver10/media/wsdl" xmlns:tt="http://www.onvif.org/ver10/schema">
              <s:Body>
                <trt:GetVideoEncoderConfigurationsResponse>
                  <trt:Configurations token="MainProfileToken_0">
                    <tt:Name>VideoEncoder_1</tt:Name>
                    <tt:UseCount>2</tt:UseCount>
                    <tt:Encoding>H265</tt:Encoding>
                    <tt:Resolution>
                      <tt:Width>2560</tt:Width>
                      <tt:Height>1440</tt:Height>
                    </tt:Resolution>
                    <tt:Quality>6.0</tt:Quality>
                    <tt:SessionTimeout>PT30S</tt:SessionTimeout>
                  </trt:Configurations>
                </trt:GetVideoEncoderConfigurationsResponse>
              </s:Body>
            </s:Envelope>
            """.trimIndent()

        val config = OnvifMediaProfileCodec.parseFirstVideoEncoderConfig(soapResponse)
        assertNotNull(config)
        assertEquals("MainProfileToken_0", config?.token)
        assertEquals("VideoEncoder_1", config?.name)
        assertEquals(2, config?.useCount)
        assertEquals(2560, config?.width)
        assertEquals(1440, config?.height)
        assertEquals("PT30S", config?.sessionTimeout)
    }

    @Test
    fun testBuildSetConfigurationClampsResolutionOver1080pAndEnforcesHardProfile() {
        val existing = VideoEncoderConfig("Token_4K", "Camera & Main", 3, "H265", 3840, 2160, 7.0f, "PT45S")
        val soap = OnvifMediaProfileCodec.buildSetConfigurationSoap(existing, HardProfileSpec())

        assertTrue(soap.contains("""token="Token_4K""""))
        assertTrue(soap.contains("Camera &amp; Main"))
        assertTrue(soap.contains(">3<"))
        assertTrue(soap.contains(">H264<"))
        assertTrue(soap.contains(">1920<"))
        assertTrue(soap.contains(">1080<"))
        assertTrue(soap.contains(">15<"))
        assertTrue(soap.contains(">1500<"))
        assertTrue(soap.contains(">30<"))
        assertTrue(soap.contains(">Main<"))
        assertTrue(soap.contains(">PT45S<"))
    }

    @Test
    fun testBuildSetConfigurationKeepsSmaller720pResolution() {
        val existing = VideoEncoderConfig("Token_720", "Sub", 1, "H264", 1280, 720, 4.0f, "PT60S")
        val soap = OnvifMediaProfileCodec.buildSetConfigurationSoap(existing, HardProfileSpec())

        assertTrue(soap.contains(">1280<"))
        assertTrue(soap.contains(">720<"))
    }
}
