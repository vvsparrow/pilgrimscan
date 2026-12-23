package com.pilgrimscan.feat.provision.codec

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorCodecMutatorTest {
    @Test
    fun testRewriteHikvisionChannelXmlScalesFpsAndClampsBitrate() {
        val raw =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <StreamingChannel>
              <id>101</id>
              <channelName>Gate</channelName>
              <Video>
                <videoCodecType>H.265</videoCodecType>
                <videoResolutionWidth>2560</videoResolutionWidth>
                <videoResolutionHeight>1440</videoResolutionHeight>
                <constantBitRate>4096</constantBitRate>
                <maxFrameRate>2500</maxFrameRate>
                <GovLength>50</GovLength>
                <H264Profile>High</H264Profile>
              </Video>
            </StreamingChannel>
            """.trimIndent()

        val updated = VendorCodecMutator.rewriteHikvisionChannelXml(raw, HardProfileSpec())
        assertNotNull(updated)
        assertTrue(updated!!.contains("<id>101</id>"))
        assertTrue(updated.contains("<channelName>Gate</channelName>"))
        assertTrue(updated.contains("<videoCodecType>H.264</videoCodecType>"))
        assertTrue(updated.contains("<videoResolutionWidth>1920</videoResolutionWidth>"))
        assertTrue(updated.contains("<videoResolutionHeight>1080</videoResolutionHeight>"))
        assertTrue(updated.contains("<constantBitRate>1500</constantBitRate>"))
        assertTrue(updated.contains("<maxFrameRate>1500</maxFrameRate>"))
        assertTrue(updated.contains("<GovLength>30</GovLength>"))
        assertTrue(updated.contains("<H264Profile>Main</H264Profile>"))
    }

    @Test
    fun testBuildDahuaEncodeSetPathContainsRequiredParameters() {
        val path = VendorCodecMutator.buildDahuaEncodeSetPath(HardProfileSpec())
        assertTrue(path.startsWith("/cgi-bin/configManager.cgi?action=setConfig"))
        assertTrue(path.contains("Compression=H.264"))
        assertTrue(path.contains("FPS=15"))
        assertTrue(path.contains("GOP=30"))
        assertTrue(path.contains("BitRate=1500"))
    }
}
