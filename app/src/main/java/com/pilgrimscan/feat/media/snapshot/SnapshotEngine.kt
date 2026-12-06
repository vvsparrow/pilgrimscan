package com.pilgrimscan.feat.media.snapshot

import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import java.io.IOException

class SnapshotEngine(
    private val callFactory: Call.Factory,
    private val uriResolver: SnapshotUriResolver = SnapshotUriResolver(),
) {
    suspend fun fetchSnapshot(device: DiscoveredDevice): ByteArray? =
        withContext(Dispatchers.IO) {
            val uris = uriResolver.resolveCandidateUris(device)
            for (uri in uris) {
                val bytes = downloadSnapshot(uri)
                if (bytes != null && bytes.isNotEmpty()) {
                    return@withContext bytes
                }
            }
            null
        }

    suspend fun resolveValidSnapshotUrl(device: DiscoveredDevice): String? =
        withContext(Dispatchers.IO) {
            val uris = uriResolver.resolveCandidateUris(device)
            for (uri in uris) {
                val bytes = downloadSnapshot(uri)
                if (bytes != null && bytes.isNotEmpty()) {
                    return@withContext uri
                }
            }
            null
        }

    private fun downloadSnapshot(url: String): ByteArray? {
        val request =
            Request
                .Builder()
                .url(url)
                .get()
                .header("Accept", "image/jpeg, image/png, */*")
                .build()

        return try {
            val response = callFactory.newCall(request).execute()
            response.use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body
                    val contentType = resp.header("Content-Type")?.lowercase().orEmpty()
                    val bytes = body?.bytes()
                    if (bytes != null && (contentType.contains("image") || isJpeg(bytes))) {
                        bytes
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    private fun isJpeg(bytes: ByteArray): Boolean {
        if (bytes.size < 3) return false
        return bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
    }
}
