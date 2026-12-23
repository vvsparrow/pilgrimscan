package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import kotlinx.coroutines.CoroutineScope

class ScannerCredentialUpdater(
    private val credentialVault: CredentialVault,
    private val inspectionCoordinator: DeviceInspectionCoordinator,
) {
    fun applyDeviceCredentials(
        scope: CoroutineScope,
        devices: List<DiscoveredDevice>,
        intent: ScannerUiIntent.SaveCredentials,
        onSiteMasterEnabled: (SiteMasterProfile) -> Unit,
        onStatusUpdated: (String, CameraAuthStatus) -> Unit,
        onSnapshotUpdated: (String, String?) -> Unit,
    ) {
        credentialVault.setCredentials(
            intent.mac,
            intent.host,
            CameraCredentials(intent.username, intent.pass),
        )
        if (intent.applyToSiteMaster && intent.pass.isNotBlank()) {
            val siteProfile = SiteMasterProfile(intent.username, intent.pass, isEnabled = true)
            credentialVault.setSiteMasterProfile(siteProfile)
            onSiteMasterEnabled(siteProfile)
        }
        inspectionCoordinator.inspectMatching(
            scope = scope,
            devices = devices,
            mac = intent.mac,
            host = intent.host,
            applyToAll = intent.applyToSiteMaster,
            onStatusUpdated = onStatusUpdated,
            onSnapshotUpdated = onSnapshotUpdated,
        )
    }

    fun applySiteMasterProfile(
        scope: CoroutineScope,
        devices: List<DiscoveredDevice>,
        username: String,
        pass: String,
        isEnabled: Boolean,
        onStatusUpdated: (String, CameraAuthStatus) -> Unit,
        onSnapshotUpdated: (String, String?) -> Unit,
    ): SiteMasterProfile {
        val profile = SiteMasterProfile(username, pass, isEnabled)
        credentialVault.setSiteMasterProfile(profile)
        inspectionCoordinator.inspectDevices(
            scope = scope,
            devices = devices,
            forceReverify = true,
            onStatusUpdated = onStatusUpdated,
            onSnapshotUpdated = onSnapshotUpdated,
        )
        return profile
    }
}
