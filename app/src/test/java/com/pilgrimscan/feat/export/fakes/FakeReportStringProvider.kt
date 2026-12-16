package com.pilgrimscan.feat.export.fakes

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class FakeReportStringProvider : ReportStringProvider {
    override val reportTitle: String = "PILGRIM CLOUD — COMMISSIONING HANDOVER REPORT"
    override val reportSubtitle: String = "ZERO-CLOUD ON-PREMISE ASSET INVENTORY & SECURITY AUDIT"
    override val metaSite: String = "Site"
    override val metaSubnet: String = "Subnet"
    override val metaDate: String = "Generated"
    override val metaTotalDevices: String = "Total Devices"
    override val thIndex: String = "#"
    override val thModelVendor: String = "Model / Vendor"
    override val thIpPort: String = "IP : Port"
    override val thMac: String = "MAC Address"
    override val thSerial: String = "Serial Number"
    override val thStatus: String = "Security Status"
    override val sigEngineer: String = "Handed Over (Engineer)"
    override val sigClient: String = "Accepted (Client)"
    override val sigDate: String = "Signature / Date"
    override val footerNote: String = "Generated offline on-device by Pilgrim Scan Ecosystem Utility. No credentials stored."
    override val defaultSiteName: String = "Pilgrim Facility"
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
