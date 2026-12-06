package com.pilgrimscan.feat.provision

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.provision.formatter.DahuaPayloadFormatter
import com.pilgrimscan.feat.provision.formatter.HikvisionPayloadFormatter
import com.pilgrimscan.feat.provision.formatter.ProvisionFormatterFactory
import com.pilgrimscan.feat.provision.formatter.UniviewPayloadFormatter
import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.provision.preset.PresetType
import com.pilgrimscan.feat.provision.preset.StreamPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorPayloadFormatterTest {
    private val sampleTarget =
        RtmpTarget(
            rawUrl = "rtmp://live.pilgrimcloud.ru:1935/live/stream_123",
            scheme = "rtmp",
            host = "live.pilgrimcloud.ru",
            port = 1935,
            app = "live",
            streamKey = "stream_123",
        )

    @Test
    fun testHikvisionPayloadFormatterGeneratesIsapiPut() {
        val formatter = HikvisionPayloadFormatter()
        val payload = formatter.format(sampleTarget)

        assertEquals("PUT", payload.httpMethod)
        assertEquals("/ISAPI/Streaming/channels/1/rtmp", payload.endpointPath)
        assertEquals("application/xml", payload.contentType)
        assertNotNull(payload.body)
        assertTrue(payload.body!!.contains("<url>rtmp://live.pilgrimcloud.ru/live/stream_123</url>"))
        assertTrue(payload.body!!.contains("<enabled>true</enabled>"))
    }

    @Test
    fun testDahuaPayloadFormatterGeneratesCgiGet() {
        val formatter = DahuaPayloadFormatter()
        val payload = formatter.format(sampleTarget)

        assertEquals("GET", payload.httpMethod)
        assertTrue(payload.endpointPath.startsWith("/cgi-bin/configManager.cgi?action=setConfig"))
        assertTrue(payload.endpointPath.contains("RTMP.Enable=true"))
        assertTrue(payload.endpointPath.contains("RTMP.Address=live.pilgrimcloud.ru"))
        assertTrue(payload.endpointPath.contains("RTMP.Port=1935"))
    }

    @Test
    fun testUniviewPayloadFormatterGeneratesLapiPut() {
        val formatter = UniviewPayloadFormatter()
        val payload = formatter.format(sampleTarget)

        assertEquals("PUT", payload.httpMethod)
        assertEquals("/LAPI/V1.0/System/Network/Interfaces/RTMP", payload.endpointPath)
        assertEquals("application/json", payload.contentType)
        assertEquals("""{"Enabled":1,"URL":"rtmp://live.pilgrimcloud.ru/live/stream_123"}""", payload.body)
    }

    @Test
    fun testStreamPresetGeneratesValidTarget() {
        val preset = StreamPreset.ALL_PRESETS.first { it.type == PresetType.PILGRIM_CLOUD }
        val target = preset.buildTarget("partner_channel_42")

        assertNotNull(target)
        assertEquals("live.pilgrimcloud.ru", target?.host)
        assertEquals("partner_channel_42", target?.streamKey)
    }
}
