package com.pilgrimscan.feat.export.provider

import android.content.Context
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.CameraAuthStatus

class ContextReportStringProvider(
    private val context: Context,
) : ReportStringProvider {
    override val reportTitle: String get() = context.getString(R.string.report_pdf_header_title)
    override val reportSubtitle: String get() = context.getString(R.string.report_pdf_header_subtitle)
    override val metaSite: String get() = context.getString(R.string.report_site_label)
    override val metaSubnet: String get() = context.getString(R.string.report_subnet_label)
    override val metaDate: String get() = context.getString(R.string.report_date_label)
    override val metaTotalDevices: String get() = context.getString(R.string.report_total_devices_label)
    override val thIndex: String get() = context.getString(R.string.report_th_index)
    override val thName: String get() = context.getString(R.string.report_th_name)
    override val thVendor: String get() = context.getString(R.string.report_th_vendor)
    override val thModel: String get() = context.getString(R.string.report_th_model)
    override val thIp: String get() = context.getString(R.string.report_th_ip)
    override val thPort: String get() = context.getString(R.string.report_th_port)
    override val thMac: String get() = context.getString(R.string.report_th_mac)
    override val thSerial: String get() = context.getString(R.string.report_th_serial)
    override val thStatus: String get() = context.getString(R.string.report_th_status)
    override val thRtsp: String get() = context.getString(R.string.report_th_rtsp)
    override val csvHeaders: String get() = context.getString(R.string.report_csv_headers)
    override val sigEngineer: String get() = context.getString(R.string.report_sig_engineer)
    override val sigClient: String get() = context.getString(R.string.report_sig_client)
    override val sigDate: String get() = context.getString(R.string.report_sig_date)
    override val footerNote: String get() = context.getString(R.string.report_footer_offline_note)
    override val defaultSiteName: String get() = context.getString(R.string.report_default_site_name)
    override val unknownSubnet: String get() = context.getString(R.string.report_unknown_subnet)
    override val genericModel: String get() = context.getString(R.string.report_generic_camera)

    override fun formatPageNumber(
        currentPage: Int,
        totalPages: Int,
    ): String = context.getString(R.string.report_page_format, currentPage, totalPages)

    override fun formatAuthStatus(status: CameraAuthStatus): String =
        when (status) {
            CameraAuthStatus.AUTHORIZED -> context.getString(R.string.auth_status_authorized)
            CameraAuthStatus.SAVED_UNVERIFIED -> context.getString(R.string.auth_status_saved_unverified)
            CameraAuthStatus.FACTORY_DEFAULT -> context.getString(R.string.auth_status_factory_default)
            CameraAuthStatus.UNAUTHORIZED -> context.getString(R.string.auth_status_unauthorized)
            CameraAuthStatus.CHECKING -> context.getString(R.string.auth_status_checking)
        }
}
