package com.pilgrimscan.feat.provision.codec

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.io.StringWriter

object OnvifMediaProfileCodec {
    private const val SOAP_NS = "http://www.w3.org/2003/05/soap-envelope"
    private const val MEDIA_NS = "http://www.onvif.org/ver10/media/wsdl"
    private const val SCHEMA_NS = "http://www.onvif.org/ver10/schema"

    fun buildGetConfigurationsSoap(): String {
        val writer = StringWriter()
        val s = XmlPullParserFactory.newInstance().newSerializer()
        s.setOutput(writer)
        s.startDocument("UTF-8", null)
        s.setPrefix("soap", SOAP_NS)
        s.setPrefix("trt", MEDIA_NS)
        s.startTag(SOAP_NS, "Envelope")
        s.startTag(SOAP_NS, "Body")
        s.startTag(MEDIA_NS, "GetVideoEncoderConfigurations")
        s.endTag(MEDIA_NS, "GetVideoEncoderConfigurations")
        s.endTag(SOAP_NS, "Body")
        s.endTag(SOAP_NS, "Envelope")
        s.endDocument()
        return writer.toString()
    }

    fun parseFirstVideoEncoderConfig(xml: String): VideoEncoderConfig? {
        if (xml.isBlank()) return null
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var inConfig = false
        var inResolution = false
        var token: String? = null
        var name = "PilgrimHardProfile"
        var useCount = 1
        var encoding = "H264"
        var width = 1920
        var height = 1080
        var quality = 5.0f
        var timeout = "PT60S"

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    if (!inConfig && tag == "Configurations") {
                        inConfig = true
                        token = parser.getAttributeValue(null, "token")
                    } else if (inConfig) {
                        when (tag) {
                            "Resolution" -> inResolution = true
                            "Name" -> name = parser.nextText().ifBlank { name }
                            "UseCount" -> useCount = parser.nextText().toIntOrNull() ?: useCount
                            "Encoding" -> encoding = parser.nextText().ifBlank { encoding }
                            "Width" -> if (inResolution) width = parser.nextText().toIntOrNull() ?: width
                            "Height" -> if (inResolution) height = parser.nextText().toIntOrNull() ?: height
                            "Quality" -> quality = parser.nextText().toFloatOrNull() ?: quality
                            "SessionTimeout" -> timeout = parser.nextText().ifBlank { timeout }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "Resolution") inResolution = false
                    if (inConfig && parser.name == "Configurations") {
                        val validToken = token?.takeIf { it.isNotBlank() } ?: return null
                        return VideoEncoderConfig(validToken, name, useCount, encoding, width, height, quality, timeout)
                    }
                }
            }
            event = parser.next()
        }
        return null
    }

    fun buildSetConfigurationSoap(
        existing: VideoEncoderConfig?,
        spec: HardProfileSpec = HardProfileSpec(),
    ): String {
        val token = existing?.token ?: "VideoEncoderToken_1"
        val name = existing?.name ?: "PilgrimHardProfile"
        val useCount = (existing?.useCount ?: 1).coerceAtLeast(1)
        val quality = existing?.quality ?: 5.0f
        val timeout = existing?.sessionTimeout ?: "PT60S"
        val (targetW, targetH) = clampResolution(existing?.width ?: 1920, existing?.height ?: 1080, spec)

        val writer = StringWriter()
        val s = XmlPullParserFactory.newInstance().newSerializer()
        s.setOutput(writer)
        s.startDocument("UTF-8", null)
        s.setPrefix("soap", SOAP_NS)
        s.setPrefix("trt", MEDIA_NS)
        s.setPrefix("tt", SCHEMA_NS)
        s.startTag(SOAP_NS, "Envelope")
        s.startTag(SOAP_NS, "Body")
        s.startTag(MEDIA_NS, "SetVideoEncoderConfiguration")
        s.startTag(MEDIA_NS, "Configuration")
        s.attribute(null, "token", token)
        writeTag(s, SCHEMA_NS, "Name", name)
        writeTag(s, SCHEMA_NS, "UseCount", useCount.toString())
        writeTag(s, SCHEMA_NS, "Encoding", "H264")
        s.startTag(SCHEMA_NS, "Resolution")
        writeTag(s, SCHEMA_NS, "Width", targetW.toString())
        writeTag(s, SCHEMA_NS, "Height", targetH.toString())
        s.endTag(SCHEMA_NS, "Resolution")
        writeTag(s, SCHEMA_NS, "Quality", quality.toString())
        s.startTag(SCHEMA_NS, "RateControl")
        writeTag(s, SCHEMA_NS, "FrameRateLimit", spec.fps.toString())
        writeTag(s, SCHEMA_NS, "EncodingInterval", "1")
        writeTag(s, SCHEMA_NS, "BitrateLimit", spec.bitrateKbps.toString())
        s.endTag(SCHEMA_NS, "RateControl")
        s.startTag(SCHEMA_NS, "H264")
        writeTag(s, SCHEMA_NS, "GovLength", spec.govLength.toString())
        writeTag(s, SCHEMA_NS, "H264Profile", spec.h264Profile)
        s.endTag(SCHEMA_NS, "H264")
        writeTag(s, SCHEMA_NS, "SessionTimeout", timeout)
        s.endTag(MEDIA_NS, "Configuration")
        writeTag(s, MEDIA_NS, "ForcePersistence", "true")
        s.endTag(MEDIA_NS, "SetVideoEncoderConfiguration")
        s.endTag(SOAP_NS, "Body")
        s.endTag(SOAP_NS, "Envelope")
        s.endDocument()
        return writer.toString()
    }

    private fun clampResolution(width: Int, height: Int, spec: HardProfileSpec): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return spec.maxWidth to spec.maxHeight
        return if (width > spec.maxWidth || height > spec.maxHeight) {
            spec.maxWidth to spec.maxHeight
        } else {
            width to height
        }
    }

    private fun writeTag(s: org.xmlpull.v1.XmlSerializer, ns: String, tag: String, value: String) {
        s.startTag(ns, tag)
        s.text(value)
        s.endTag(ns, tag)
    }
}
