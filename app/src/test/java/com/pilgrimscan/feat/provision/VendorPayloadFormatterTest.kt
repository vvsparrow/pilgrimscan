package com.pilgrimscan.feat.provision

import com.pilgrimscan.feat.provision.formatter.DahuaPayloadFormatter
import com.pilgrimscan.feat.provision.formatter.HikvisionPayloadFormatter
import com.pilgrimscan.feat.provision.formatter.UniviewPayloadFormatter
import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser
import com.pilgrimscan.feat.provision.preset.PresetType
import com.pilgrimscan.feat.provision.preset.StreamPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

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
    fun testHikvisionXmlEscapesQueryKeyAndSpecialCharacters() {
        val cloudTarget = RtmpUrlParser.parse("rtmp://193.233.217.37:1935/live/cam1?key=abc<1>&mode=push")!!
        val payload = HikvisionPayloadFormatter().format(cloudTarget)
        val xml = payload.body!!

        assertTrue(xml.contains("&amp;mode=push"))
        assertTrue(xml.contains("&lt;1&gt;"))

        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var parsedUrl: String? = null
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "url") {
                parsedUrl = parser.nextText()
            }
            parser.next()
        }
        assertEquals("rtmp://193.233.217.37/live/cam1?key=abc<1>&mode=push", parsedUrl)
    }

    @Test
    fun testDahuaPayloadFormatterGeneratesCgiGetAndEncodesQueryKey() {
        val cloudTarget = RtmpUrlParser.parse("rtmp://193.233.217.37:1935/live/cam1?key=secret&x=1")!!
        val payload = DahuaPayloadFormatter().format(cloudTarget)

        assertEquals("GET", payload.httpMethod)
        assertTrue(payload.endpointPath.startsWith("/cgi-bin/configManager.cgi?action=setConfig"))
        assertTrue(payload.endpointPath.contains("RTMP.Enable=true"))
        assertTrue(payload.endpointPath.contains("RTMP.Address=193.233.217.37"))
        assertTrue(payload.endpointPath.contains("RTMP.Port=1935"))
        assertFalse(payload.endpointPath.contains("&x=1"))

        val rtmpUrlParam = payload.endpointPath.substringAfter("RTMP.URL=")
        val decoded = URLDecoder.decode(rtmpUrlParam, StandardCharsets.UTF_8.name())
        assertEquals("rtmp://193.233.217.37/live/cam1?key=secret&x=1", decoded)
    }

    @Test
    fun testUniviewPayloadFormatterGeneratesLapiStreamingsPostAndEscapesQuotes() {
        val standardPayload = UniviewPayloadFormatter().format(sampleTarget)
        assertEquals("POST", standardPayload.httpMethod)
        assertEquals("/LAPI/V1.0/Channels/0/Media/Video/Streams/0/Streamings", standardPayload.endpointPath)
        assertEquals("application/json", standardPayload.contentType)
        assertEquals(
            """{"Src":{"StreamID":0},"Dest":{"Address":"rtmp://live.pilgrimcloud.ru/live/stream_123","Port":1935},"TransMode":13,"IsReservedAfterReboot":1}""",
            standardPayload.body,
        )

        val specialTarget = RtmpUrlParser.parse("""rtmp://193.233.217.37/live/cam?key="a"&b=\c""")!!
        val escapedPayload = UniviewPayloadFormatter().format(specialTarget)
        assertTrue(escapedPayload.body!!.contains("""\"a\""""))
        assertTrue(escapedPayload.body!!.contains("""\\c"""))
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
