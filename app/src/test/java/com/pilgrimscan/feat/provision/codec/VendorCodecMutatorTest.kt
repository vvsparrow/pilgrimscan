package com.pilgrimscan.feat.provision.codec

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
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

    @Test
    fun testRewriteUniviewDetailInfosJsonForcesH264AndClampsLimits() {
        val raw =
            """
            {"Response":{"StatusCode":0,"Data":{"Num":2,"VideoStreamInfos":[
              {"ID":0,"Enabled":1,"VideoEncodeInfo":{"EncodeFormat":2,"Resolution":{"Width":2560,"Height":1440},"BitRate":2048,"FrameRate":25,"IFrameInterval":50,"BitRateType":0}},
              {"ID":1,"Enabled":1,"VideoEncodeInfo":{"EncodeFormat":2,"Resolution":{"Width":720,"Height":576},"BitRate":512,"FrameRate":25,"IFrameInterval":50,"BitRateType":0}}
            ]}}}
            """.trimIndent()

        val updated = VendorCodecMutator.rewriteUniviewDetailInfosJson(raw, HardProfileSpec())
        assertNotNull(updated)
        val parsed = Json.parseToJsonElement(updated!!).jsonObject
        val streams = parsed["VideoStreamInfos"]!!.jsonArray

        val main = streams[0].jsonObject["VideoEncodeInfo"]!!.jsonObject
        assertEquals(1, main["EncodeFormat"]?.jsonPrimitive?.intOrNull)
        assertEquals(15, main["FrameRate"]?.jsonPrimitive?.intOrNull)
        assertEquals(30, main["IFrameInterval"]?.jsonPrimitive?.intOrNull)
        assertEquals(1500, main["BitRate"]?.jsonPrimitive?.intOrNull)
        assertEquals(1920, main["Resolution"]?.jsonObject?.get("Width")?.jsonPrimitive?.intOrNull)

        val sub = streams[1].jsonObject["VideoEncodeInfo"]!!.jsonObject
        assertEquals(1, sub["EncodeFormat"]?.jsonPrimitive?.intOrNull)
        assertEquals(512, sub["BitRate"]?.jsonPrimitive?.intOrNull)
        assertEquals(720, sub["Resolution"]?.jsonObject?.get("Width")?.jsonPrimitive?.intOrNull)
    }

    @Test
    fun testRewriteUniviewAudioInputJsonUnmutesAndForcesG711a() {
        val raw =
            """
            {"Response":{"StatusCode":0,"Data":{"IsMute":1,"Type":0,"EncodeFormat":2,"SampleRate":0,"InputGain":128,"AudioInputNum":1,"AudioInputList":[{"ID":1,"Enabled":0,"Mode":1}]}}}
            """.trimIndent()

        val updated = VendorCodecMutator.rewriteUniviewAudioInputJson(raw)
        assertNotNull(updated)
        val parsed = Json.parseToJsonElement(updated!!).jsonObject
        assertEquals(0, parsed["IsMute"]?.jsonPrimitive?.intOrNull)
        assertEquals(1, parsed["EncodeFormat"]?.jsonPrimitive?.intOrNull)
        assertEquals(1, parsed["AudioInputList"]?.jsonArray?.get(0)?.jsonObject?.get("Enabled")?.jsonPrimitive?.intOrNull)
    }
}
