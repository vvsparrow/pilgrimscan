package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.core.network.MulticastLockDelegate
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.dahua.DahuaDiscoverySource
import com.pilgrimscan.feat.discovery.fallback.SubnetScannerSource
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import com.pilgrimscan.feat.ui.model.CloudAuthUiStep
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModelCloudTest {
    private class FakeTokens(
        var value: String? = null,
    ) : TokenStorage {
        override fun getAuthToken(): String? = value
        override fun saveAuthToken(token: String) {
            value = token
        }
        override fun clearAuthToken() {
            value = null
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testCloudLoginMfaAndClaimTokenLifecycle() =
        runBlocking {
            val tokens = FakeTokens()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val path = chain.request().url.encodedPath
                        val body =
                            when {
                                path.endsWith("/auth/login") ->
                                    """{"token_type":"bearer","mfa_required":true,"mfa_ticket":"mfa_t1","channel":"email"}"""
                                path.endsWith("/auth/mfa/verify") ->
                                    """{"access_token":"jwt_partner_01","token_type":"bearer"}"""
                                else -> """{}"""
                            }
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(body.toResponseBody("application/json".toMediaType()))
                            .build()
                    }.build()

            val vm = createViewModel(tokens, PilgrimApiClient(client, tokens))
            assertFalse(vm.uiState.value.isCloudAuthenticated)

            vm.handleIntent(ScannerUiIntent.OpenCloudAuth)
            assertEquals(CloudAuthUiStep.LOGIN, vm.uiState.value.cloudAuthStep)

            vm.handleIntent(ScannerUiIntent.SubmitCloudLogin("installer@pilgrimcloud.ru", "pass"))
            val mfaState = withTimeout(2000) { vm.uiState.first { it.cloudAuthStep == CloudAuthUiStep.MFA } }
            assertEquals("mfa_t1", mfaState.cloudMfaTicket)

            vm.handleIntent(ScannerUiIntent.SubmitCloudMfa("654321"))
            val authedState = withTimeout(2000) { vm.uiState.first { it.isCloudAuthenticated } }
            assertTrue(authedState.isCloudAuthenticated)
            assertEquals(CloudAuthUiStep.IDLE, authedState.cloudAuthStep)
            assertEquals("jwt_partner_01", tokens.getAuthToken())

            vm.handleIntent(ScannerUiIntent.UpdateClaimToken("  claim_obj_99  "))
            assertEquals("claim_obj_99", vm.uiState.value.claimToken)

            vm.handleIntent(ScannerUiIntent.UpdateClaimToken("   "))
            assertNull(vm.uiState.value.claimToken)

            vm.handleIntent(ScannerUiIntent.LogoutCloud)
            assertFalse(vm.uiState.value.isCloudAuthenticated)
            assertNull(tokens.getAuthToken())
        }

    private fun createViewModel(tokens: TokenStorage, apiClient: PilgrimApiClient): ScannerViewModel {
        val fakeLock =
            WifiLockManager {
                object : MulticastLockDelegate {
                    override val isHeld = false
                    override fun acquire() {}
                    override fun release() {}
                }
            }
        val resolver = NetworkInterfaceResolver()
        val discovery =
            DiscoveryCoordinator(
                onvifClient = OnvifDiscoveryClient(fakeLock, resolver),
                sadpClient = SadpDiscoveryClient(fakeLock),
                dahuaSource = DahuaDiscoverySource(fakeLock),
                subnetScanner = SubnetScannerSource(),
            )
        return ScannerViewModel(discovery, resolver, CredentialVault(), tokenStorage = tokens, apiClient = apiClient)
    }
}
