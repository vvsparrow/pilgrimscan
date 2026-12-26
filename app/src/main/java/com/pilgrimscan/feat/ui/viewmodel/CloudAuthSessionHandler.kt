package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import com.pilgrimscan.feat.ui.model.CloudAuthUiStep
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.model.ScannerUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CloudAuthSessionHandler(
    private val tokenStorage: TokenStorage?,
    private val apiClient: PilgrimApiClient?,
) {
    fun hasValidToken(): Boolean = !tokenStorage?.getAuthToken().isNullOrBlank()

    fun handle(
        intent: ScannerUiIntent,
        scope: CoroutineScope,
        uiState: MutableStateFlow<ScannerUiState>,
    ): Boolean {
        when (intent) {
            is ScannerUiIntent.OpenCloudAuth ->
                uiState.update {
                    it.copy(
                        cloudAuthStep = CloudAuthUiStep.LOGIN,
                        cloudAuthError = null,
                        cloudMfaTicket = null,
                        lastCloudEmail = tokenStorage?.getLastEmail().orEmpty(),
                    )
                }
            is ScannerUiIntent.DismissCloudAuth ->
                uiState.update { it.copy(cloudAuthStep = CloudAuthUiStep.IDLE, cloudAuthError = null, isCloudAuthLoading = false) }
            is ScannerUiIntent.SubmitCloudLogin -> login(intent.email, intent.password, scope, uiState)
            is ScannerUiIntent.SubmitCloudMfa -> verifyMfa(intent.code, scope, uiState)
            is ScannerUiIntent.PollCloudMfa -> pollMfa(scope, uiState)
            is ScannerUiIntent.LogoutCloud -> {
                tokenStorage?.clearAuthToken()
                uiState.update { it.copy(isCloudAuthenticated = false, pendingCloudSlots = emptyList()) }
            }
            else -> return false
        }
        return true
    }

    private fun login(email: String, password: String, scope: CoroutineScope, uiState: MutableStateFlow<ScannerUiState>) {
        val client = apiClient ?: return
        val cleanEmail = email.trim()
        if (cleanEmail.isNotEmpty()) {
            tokenStorage?.saveLastEmail(cleanEmail)
        }
        uiState.update { it.copy(isCloudAuthLoading = true, cloudAuthError = null, lastCloudEmail = cleanEmail) }
        scope.launch {
            client.login(cleanEmail, password).fold(
                onSuccess = { resp ->
                    if (!resp.accessToken.isNullOrBlank()) {
                        uiState.update {
                            it.copy(isCloudAuthLoading = false, isCloudAuthenticated = true, cloudAuthStep = CloudAuthUiStep.IDLE)
                        }
                    } else {
                        uiState.update {
                            it.copy(
                                isCloudAuthLoading = false,
                                cloudAuthStep = CloudAuthUiStep.MFA,
                                cloudMfaTicket = resp.mfaTicket,
                                cloudMfaChannel = resp.channel,
                            )
                        }
                    }
                },
                onFailure = { err -> uiState.update { it.copy(isCloudAuthLoading = false, cloudAuthError = err.message) } },
            )
        }
    }

    private fun verifyMfa(code: String, scope: CoroutineScope, uiState: MutableStateFlow<ScannerUiState>) {
        val client = apiClient ?: return
        val ticket = uiState.value.cloudMfaTicket ?: return
        uiState.update { it.copy(isCloudAuthLoading = true, cloudAuthError = null) }
        scope.launch {
            client.verifyMfa(ticket, code).fold(
                onSuccess = {
                    uiState.update { it.copy(isCloudAuthLoading = false, isCloudAuthenticated = true, cloudAuthStep = CloudAuthUiStep.IDLE) }
                },
                onFailure = { err -> uiState.update { it.copy(isCloudAuthLoading = false, cloudAuthError = err.message) } },
            )
        }
    }

    private fun pollMfa(scope: CoroutineScope, uiState: MutableStateFlow<ScannerUiState>) {
        val client = apiClient ?: return
        val ticket = uiState.value.cloudMfaTicket ?: return
        uiState.update { it.copy(isCloudAuthLoading = true, cloudAuthError = null) }
        scope.launch {
            client.pollMfa(ticket).fold(
                onSuccess = { resp ->
                    val ok = !resp.accessToken.isNullOrBlank()
                    uiState.update {
                        it.copy(
                            isCloudAuthLoading = false,
                            isCloudAuthenticated = ok || it.isCloudAuthenticated,
                            cloudAuthStep = if (ok) CloudAuthUiStep.IDLE else it.cloudAuthStep,
                        )
                    }
                },
                onFailure = { err -> uiState.update { it.copy(isCloudAuthLoading = false, cloudAuthError = err.message) } },
            )
        }
    }
}
