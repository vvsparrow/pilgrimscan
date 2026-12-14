package com.pilgrimscan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.dahua.DahuaDiscoverySource
import com.pilgrimscan.feat.discovery.fallback.SubnetScannerSource
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel
import com.pilgrimscan.ui.ScannerScreen
import com.pilgrimscan.ui.theme.PilgrimScanTheme

class MainActivity : ComponentActivity() {
    private val wifiLockManager by lazy { WifiLockManager(this) }
    private val networkResolver by lazy { NetworkInterfaceResolver() }
    private val credentialVault by lazy { CredentialVault(applicationContext) }

    private val coordinator by lazy {
        DiscoveryCoordinator(
            onvifClient = OnvifDiscoveryClient(wifiLockManager, networkResolver),
            sadpClient = SadpDiscoveryClient(wifiLockManager),
            dahuaSource = DahuaDiscoverySource(wifiLockManager),
            subnetScanner = SubnetScannerSource(),
        )
    }

    private val viewModel by lazy {
        ScannerViewModel(coordinator, networkResolver, credentialVault)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PilgrimScanTheme {
                ScannerScreen(
                    viewModel = viewModel,
                    credentialVault = credentialVault,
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
