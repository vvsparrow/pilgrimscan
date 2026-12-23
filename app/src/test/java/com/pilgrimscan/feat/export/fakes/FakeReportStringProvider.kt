package com.pilgrimscan.feat.export.fakes

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class FakeReportStringProvider : ReportStringProvider {
    override val reportTitle: String = "CCTV COMMISSIONING HANDOVER ACT"
    override val reportSubtitle: String = "PILGRIM CLOUD SURVEILLANCE ECOSYSTEM"
    override val metaSite: String = "Site Name"
    override val metaSubnet: String = "Network CIDR"
    override val metaDate: String = "Generated At"
    override val metaTotalDevices: String = "Total Units"
    override val thIndex: String = "#"
    override val thName: String = "Name"
    override val thVendor: String = "Vendor"
    override val thModel: String = "Model"
    override val thIp: String = "IP"
    override val thPort: String = "Port"
    override val thMac: String = "MAC Address"
    override val thSerial: String = "Serial Number"
    override val thStatus: String = "Status"
    override val thRtsp: String = "RTSP URL"
    override val csvHeaders: String = "Index,Vendor,Model,IP Address,HTTP Port,MAC Address,Serial Number,Security Status,RTSP URL"
    override val sigEngineer: String = "Commissioning Engineer:"
    override val sigClient: String = "Customer Representative:"
    override val sigDate: String = "Date / Stamp:"
    override val footerNote: String = ""
    override val defaultSiteName: String = "Pilgrim Facility"
    override val unknownSubnet: String = "Unknown Subnet"
    override val genericModel: String = "Generic IP Camera"

    override fun formatPageNumber(
        currentPage: Int,
        totalPages: Int,
    ): String = "Page $currentPage of $totalPages"

    override fun formatAuthStatus(status: CameraAuthStatus): String =
        when (status) {
            CameraAuthStatus.AUTHORIZED -> "Authorized"
            CameraAuthStatus.SAVED_UNVERIFIED -> "Saved (Unverified)"
            CameraAuthStatus.FACTORY_DEFAULT -> "Factory Default"
            CameraAuthStatus.UNAUTHORIZED -> "Unauthorized"
            CameraAuthStatus.CHECKING -> "Checking"
        }
}
