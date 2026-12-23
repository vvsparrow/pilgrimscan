package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.core.network.MulticastLockDelegate
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationOutcome
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.auth.verifier.CredentialVerifier
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.dahua.DahuaDiscoverySource
import com.pilgrimscan.feat.discovery.fallback.SubnetScannerSource
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import com.pilgrimscan.feat.media.snapshot.SnapshotEngine
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModelInspectionTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testSaveSiteMasterReverifiesAndResolvesSnapshots() =
        runBlocking {
            val fakeVerifier =
                object : CredentialVerifier {
                    override suspend fun verify(device: DiscoveredDevice, credentials: CameraCredentials) =
                        if (credentials.username == "admin" && credentials.password == "ValidMaster#2026") {
                            AuthVerificationOutcome.VERIFIED
                        } else {
                            AuthVerificationOutcome.REJECTED
                        }
                }
            val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
            val okHttp =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "image/jpeg")
                            .body(jpeg.toResponseBody("image/jpeg".toMediaType()))
                            .build()
                    }.build()

            val vault = CredentialVault()
            val store = AuthVerificationStore()
            val evaluator = AuthStatusEvaluator(vault, store)
            val coordinator = DeviceInspectionCoordinator(vault, store, evaluator, fakeVerifier, SnapshotEngine(okHttp))
            val vm = createViewModel(vault, store, evaluator, fakeVerifier, SnapshotEngine(okHttp))
            val hikvision = DiscoveredDevice("AA:BB:CC:00:11:22", "192.168.1.64", vendor = CameraVendor.HIKVISION)

            vm.handleIntent(ScannerUiIntent.SaveSiteMasterProfile("wrong", "WrongPass#2026", true))
            assertEquals(1L, vm.uiState.value.credentialsRevision)

            val wrongStatuses = mutableListOf<CameraAuthStatus>()
            val wrongSnapshotDone = CompletableDeferred<String?>()
            coordinator.inspectSingleDevice(
                scope = this,
                device = hikvision,
                forceReverify = true,
                onStatusUpdated = { _, status -> wrongStatuses.add(status) },
                onSnapshotUpdated = { _, url -> wrongSnapshotDone.complete(url) },
            )
            assertNull(wrongSnapshotDone.await())
            assertEquals(listOf(CameraAuthStatus.CHECKING, CameraAuthStatus.UNAUTHORIZED), wrongStatuses)

            vm.handleIntent(ScannerUiIntent.SaveSiteMasterProfile("admin", "ValidMaster#2026", true))
            val okStatuses = mutableListOf<CameraAuthStatus>()
            val okSnapshotDone = CompletableDeferred<String?>()
            coordinator.inspectSingleDevice(
                scope = this,
                device = hikvision,
                forceReverify = true,
                onStatusUpdated = { _, status -> okStatuses.add(status) },
                onSnapshotUpdated = { _, url -> okSnapshotDone.complete(url) },
            )
            val resolvedSnapshot = okSnapshotDone.await()
            assertEquals(listOf(CameraAuthStatus.CHECKING, CameraAuthStatus.AUTHORIZED), okStatuses)
            assertEquals("http://192.168.1.64:80/ISAPI/Streaming/channels/101/picture", resolvedSnapshot)
        }

    private fun createViewModel(
        vault: CredentialVault,
        store: AuthVerificationStore,
        evaluator: AuthStatusEvaluator,
        verifier: CredentialVerifier,
        snapshotEngine: SnapshotEngine,
    ): ScannerViewModel {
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
        return ScannerViewModel(discovery, resolver, vault, store, evaluator, verifier, snapshotEngine)
    }
}
