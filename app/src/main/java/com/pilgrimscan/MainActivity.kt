package com.pilgrimscan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.auth.digest.DigestAuthenticator
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.auth.verifier.NetworkCredentialVerifier
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.dahua.DahuaDiscoverySource
import com.pilgrimscan.feat.discovery.fallback.SubnetScannerSource
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import com.pilgrimscan.feat.media.snapshot.CoilImageLoaderFactory
import com.pilgrimscan.feat.media.snapshot.SnapshotEngine
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel
import com.pilgrimscan.ui.ScannerScreen
import com.pilgrimscan.ui.theme.PilgrimScanTheme
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private val wifiLockManager by lazy { WifiLockManager(this) }
    private val networkResolver by lazy { NetworkInterfaceResolver() }
    private val credentialVault by lazy { CredentialVault(applicationContext) }
    private val verificationStore by lazy { AuthVerificationStore() }
    private val authEvaluator by lazy { AuthStatusEvaluator(credentialVault, verificationStore) }

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .authenticator(DigestAuthenticator(credentialVault))
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    private val snapshotEngine by lazy { SnapshotEngine(okHttpClient) }
    private val credentialVerifier by lazy { NetworkCredentialVerifier(okHttpClient) }
    private val imageLoader by lazy { CoilImageLoaderFactory.create(applicationContext, okHttpClient) }

    private val coordinator by lazy {
        DiscoveryCoordinator(
            onvifClient = OnvifDiscoveryClient(wifiLockManager, networkResolver),
            sadpClient = SadpDiscoveryClient(wifiLockManager),
            dahuaSource = DahuaDiscoverySource(wifiLockManager),
            subnetScanner = SubnetScannerSource(),
        )
    }

    private val viewModel by lazy {
        ScannerViewModel(
            coordinator = coordinator,
            networkResolver = networkResolver,
            credentialVault = credentialVault,
            verificationStore = verificationStore,
            authEvaluator = authEvaluator,
            credentialVerifier = credentialVerifier,
            snapshotEngine = snapshotEngine,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PilgrimScanTheme {
                ScannerScreen(
                    viewModel = viewModel,
                    credentialVault = credentialVault,
                    authEvaluator = authEvaluator,
                    imageLoader = imageLoader,
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        coordinator.stopDiscovery()
        wifiLockManager.release()
    }
}
