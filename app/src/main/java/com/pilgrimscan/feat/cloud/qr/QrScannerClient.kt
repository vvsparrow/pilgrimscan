package com.pilgrimscan.feat.cloud.qr

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface QrScanOutcome {
    data class Success(val rawValue: String) : QrScanOutcome
    data object Cancelled : QrScanOutcome
    data object Unavailable : QrScanOutcome
    data class Failed(val reason: String) : QrScanOutcome
}

interface QrScannerClient {
    suspend fun scanQr(): QrScanOutcome
}

class GmsQrScannerClient(
    private val context: Context,
) : QrScannerClient {
    override suspend fun scanQr(): QrScanOutcome {
        val availability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        if (availability != ConnectionResult.SUCCESS) {
            return QrScanOutcome.Unavailable
        }

        val options =
            GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()

        return suspendCancellableCoroutine { cont ->
            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue?.trim().orEmpty()
                    if (cont.isActive) {
                        if (raw.isNotEmpty()) {
                            cont.resume(QrScanOutcome.Success(raw))
                        } else {
                            cont.resume(QrScanOutcome.Failed("Empty QR payload"))
                        }
                    }
                }
                .addOnCanceledListener {
                    if (cont.isActive) cont.resume(QrScanOutcome.Cancelled)
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) {
                        val msg = err.message.orEmpty()
                        if (msg.contains("unavailable", ignoreCase = true) || msg.contains("Play Services", ignoreCase = true)) {
                            cont.resume(QrScanOutcome.Unavailable)
                        } else {
                            cont.resume(QrScanOutcome.Failed(msg.ifBlank { "QR scan failed" }))
                        }
                    }
                }
        }
    }
}
