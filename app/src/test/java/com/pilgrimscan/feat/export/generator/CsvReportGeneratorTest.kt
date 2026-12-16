package com.pilgrimscan.feat.export.generator

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.export.fakes.FakeReportStringProvider
import com.pilgrimscan.feat.export.model.CommissionedDeviceItem
import com.pilgrimscan.feat.export.model.CommissioningReport
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvReportGeneratorTest {
    private val generator = CsvReportGenerator()
    private val stringProvider = FakeReportStringProvider()

    @Test
    fun givenReport_whenGenerate_thenReturnsMetadataAndHeaders() {
        val report = CommissioningReport(
            siteName = "Warehouse 4",
            generatedAt = "2026-12-15 12:00:00",
            subnetCidr = "192.168.1.0/24",
            totalDevices = 0,
            devices = emptyList()
        )

        val csv = generator.generate(report, stringProvider)

        assertTrue(csv.contains("# Site: Warehouse 4"))
        assertTrue(csv.contains("# Subnet: 192.168.1.0/24"))
        assertTrue(csv.contains("# Total Devices: 0"))
        assertTrue(csv.contains("Index,Vendor,Model,IP Address,HTTP Port,MAC Address,Serial Number,Security Status,RTSP URL"))
    }

    @Test
    fun givenReportWithDevices_whenGenerate_thenEscapesValues() {
        val report = CommissioningReport(
            siteName = "Plant, Unit \"A\"",
            generatedAt = "2026-12-15 12:00:00",
            subnetCidr = "10.0.0.0/24",
            totalDevices = 1,
            devices = listOf(
                CommissionedDeviceItem(
                    index = 1,
                    model = "C310, Special",
                    vendor = "TP-Link / Tapo",
                    ipAddress = "10.0.0.182",
                    port = 2020,
                    macAddress = "8C:90:2D:F6:4C:B9",
                    serialNumber = "SN123456",
                    rtspUrl = "rtsp://10.0.0.182:554/stream1",
                    authStatus = CameraAuthStatus.AUTHORIZED
                )
            )
        )

        val csv = generator.generate(report, stringProvider)

        assertTrue(csv.contains("# Site: \"Plant, Unit \"\"A\"\"\""))
        assertTrue(csv.contains("\"C310, Special\""))
        assertTrue(csv.contains("8C:90:2D:F6:4C:B9"))
        assertTrue(csv.contains("rtsp://10.0.0.182:554/stream1"))
        assertTrue(csv.contains("Authorized"))
    }
}
