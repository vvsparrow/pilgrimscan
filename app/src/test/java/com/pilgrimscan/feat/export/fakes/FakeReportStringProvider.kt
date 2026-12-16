package com.pilgrimscan.feat.export.fakes

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class FakeReportStringProvider : ReportStringProvider {
    override val reportTitle: String = "Commissioning Handover Act"
    override val reportSubtitle: String = "Inventory and security audit report"
    override val metaSite: String = "Site"
    override val metaSubnet: String = "Subnet"
    override val metaDate: String = "Generated"
    override val metaTotalDevices: String = "Total Devices"
    override val thIndex: String = "#"
    override val thVendor: String = "Vendor"
    override val thModel: String = "Model"
    override val thIp: String = "IP Address"
    override val thPort: String = "Port"
    override val thMac: String = "MAC Address"
    override val thSerial: String = "Serial Number"
    override val thStatus: String = "Status"
    override val thRtsp: String = "RTSP URL"
    override val csvHeaders: String = "Index,Vendor,Model,IP Address,HTTP Port,MAC Address,Serial Number,Security Status,RTSP URL"
    override val sigEngineer: String = "Handed Over (Engineer)"
    override val sigClient: String = "Accepted (Client)"
    override val sigDate: String = "Signature / Date"
    override val footerNote: String = "Generated locally on-device. No credentials stored."
    override val defaultSiteName: String = "Local Facility"
    override val unknownSubnet: String = "Unknown Subnet"
    override val genericModel: String = "Generic IP Camera"

    override fun formatPageNumber(currentPage: Int, totalPages: Int): String {
        return "Page $currentPage of $totalPages"
    }

    override fun formatAuthStatus(status: CameraAuthStatus): String {
        return when (status) {
            CameraAuthStatus.AUTHORIZED -> "Authorized"
            CameraAuthStatus.FACTORY_DEFAULT -> "Default Password (Risk)"
            CameraAuthStatus.UNAUTHORIZED -> "Auth Required"
            CameraAuthStatus.CHECKING -> "Checking..."
        }
    }
}
