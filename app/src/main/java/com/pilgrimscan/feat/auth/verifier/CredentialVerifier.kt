package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

interface CredentialVerifier {
    suspend fun verify(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ): AuthVerificationOutcome
}
