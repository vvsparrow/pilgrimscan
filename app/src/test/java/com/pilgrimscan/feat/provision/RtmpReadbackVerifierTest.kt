package com.pilgrimscan.feat.provision

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.provision.coordinator.ReadbackResult
import com.pilgrimscan.feat.provision.coordinator.RtmpReadbackVerifier
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Test

class RtmpReadbackVerifierTest {
    private val verifier = RtmpReadbackVerifier(OkHttpClient())
    private val target = RtmpUrlParser.parse("rtmp://193.233.217.37/live/cam_01?key=secret")!!

    @Test
    fun testUniviewStreamingsListReadbackMatchesTransMode13WithControlBytes() {
        val ctrl = "\u0001"
        val body =
            """
            {"Response":{"StatusCode":0,"Data":{"Num":1,"StreamingInfoList":[{"ID":"autosendvideoxxx1","Src":{"StreamID":0,"Address":"$ctrl"},"Dest":{"Address":"rtmp://193.233.217.37/live/cam_01?key=secret","Port":1935},"TransMode":13,"IsReservedAfterReboot":1,"Status":2}]}}}
            """.trimIndent()
        val result = verifier.validateBody(CameraVendor.UNIVIEW, body, target)
        assertTrue(result is ReadbackResult.Verified)
    }

    @Test
    fun testUniviewStreamingsListRejectsNonRtmpMode() {
        val body =
            """
            {"Response":{"StatusCode":0,"Data":{"Num":1,"StreamingInfoList":[{"ID":1,"Src":{"StreamID":0},"Dest":{"Address":"rtmp://193.233.217.37/live/cam_01?key=secret","Port":5000},"TransMode":0,"Status":2}]}}}
            """.trimIndent()
        val result = verifier.validateBody(CameraVendor.UNIVIEW, body, target)
        assertTrue(result is ReadbackResult.Mismatch)
    }

    @Test
    fun testHikvisionAndDahuaReadbackBodies() {
        val hik = verifier.validateBody(CameraVendor.HIKVISION, "<RTMP><enabled>true</enabled><url>rtmp://193.233.217.37/live/cam_01?key=secret</url></RTMP>", target)
        val dahua = verifier.validateBody(CameraVendor.DAHUA, "table.RTMP.Enable=true\ntable.RTMP.Address=193.233.217.37\ntable.RTMP.URL=rtmp://193.233.217.37/live/cam_01", target)
        assertTrue(hik is ReadbackResult.Verified)
        assertTrue(dahua is ReadbackResult.Verified)
    }
}
