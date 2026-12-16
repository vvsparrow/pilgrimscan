package com.pilgrimscan.feat.export.provider

import com.pilgrimscan.feat.auth.model.CameraAuthStatus

interface ReportStringProvider {
    val reportTitle: String
    val reportSubtitle: String
    val metaSite: String
    val metaSubnet: String
    val metaDate: String
    val metaTotalDevices: String
    val thIndex: String
    val thName: String
    val thVendor: String
    val thModel: String
    val thIp: String
    val thPort: String
    val thMac: String
    val thSerial: String
    val thStatus: String
    val thRtsp: String
    val csvHeaders: String
    val sigEngineer: String
    val sigClient: String
    val sigDate: String
    val footerNote: String
    val defaultSiteName: String
    val unknownSubnet: String
    val genericModel: String

    fun formatPageNumber(currentPage: Int, totalPages: Int): String
    fun formatAuthStatus(status: CameraAuthStatus): String
}
