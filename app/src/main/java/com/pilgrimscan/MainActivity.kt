package com.pilgrimscan

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.auth.digest.DigestAuthenticator
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.auth.verifier.NetworkCredentialVerifier
import com.pilgrimscan.feat.cloud.batch.BatchDeviceRunner
import com.pilgrimscan.feat.cloud.batch.BatchOnboardingCoordinator
import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.EncryptedTokenStorage
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.dahua.DahuaDiscoverySource
import com.pilgrimscan.feat.discovery.fallback.SubnetScannerSource
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import com.pilgrimscan.feat.media.snapshot.CoilImageLoaderFactory
import com.pilgrimscan.feat.media.snapshot.SnapshotEngine
import com.pilgrimscan.feat.provision.codec.HardProfileConfigurator
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.coordinator.RtmpReadbackVerifier
import com.pilgrimscan.feat.provision.haptic.AndroidHapticController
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

    private val cloudOkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val snapshotEngine by lazy { SnapshotEngine(okHttpClient) }
    private val credentialVerifier by lazy { NetworkCredentialVerifier(okHttpClient) }
    private val imageLoader by lazy { CoilImageLoaderFactory.create(applicationContext, okHttpClient) }
    private val hapticController by lazy { AndroidHapticController(applicationContext) }
    private val hardProfileConfigurator by lazy { HardProfileConfigurator(okHttpClient) }
    private val provisioningCoordinator by lazy { ProvisioningCoordinator(okHttpClient, hapticController) }
    private val tokenStorage by lazy { EncryptedTokenStorage(applicationContext) }
    private val apiClient by lazy { PilgrimApiClient(cloudOkHttpClient, tokenStorage) }
    private val cloudBridge by lazy { CloudProvisioningBridge(apiClient, provisioningCoordinator, hardProfileConfigurator) }
    private val batchRunner by lazy {
        BatchDeviceRunner(
            apiClient = apiClient,
            credentialVault = credentialVault,
            credentialVerifier = credentialVerifier,
            hardProfileConfigurator = hardProfileConfigurator,
            provisioningCoordinator = provisioningCoordinator,
            readbackVerifier = RtmpReadbackVerifier(okHttpClient),
            heartbeatAttempts = 10,
        )
    }
    private val batchCoordinator by lazy { BatchOnboardingCoordinator(cloudBridge, batchRunner) }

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
            provisioningCoordinator = provisioningCoordinator,
            tokenStorage = tokenStorage,
            apiClient = apiClient,
            batchCoordinator = batchCoordinator,
            cloudBridge = cloudBridge,
            hapticController = hapticController,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val attrs = window.attributes
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.attributes = attrs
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
