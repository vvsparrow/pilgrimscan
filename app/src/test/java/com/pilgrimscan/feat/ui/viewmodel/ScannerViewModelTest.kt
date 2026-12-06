package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.pilgrimcloud.scan.discovery.dahua.DahuaDiscoverySource
import ru.pilgrimcloud.scan.discovery.fallback.SubnetScannerSource

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialUiState() {
        val vm = createViewModel()
        val state = vm.uiState.value
        assertEquals(false, state.isScanning)
        assertTrue(state.devices.isEmpty())
        assertEquals("", state.searchQuery)
        assertNull(state.selectedVendorFilter)
    }

    @Test
    fun testFilterByVendorAndQuery() {
        val vm = createViewModel()
        val hikvision = DiscoveredDevice("AA:01", "192.168.1.10", vendor = CameraVendor.HIKVISION, model = "DS-2CD")
        val dahua = DiscoveredDevice("AA:02", "192.168.1.20", vendor = CameraVendor.DAHUA, model = "IPC-HFW")

        val stateWithDevices = vm.uiState.value.copy(devices = listOf(hikvision, dahua))
        assertEquals(2, stateWithDevices.filteredDevices.size)

        val filteredByHik = stateWithDevices.copy(selectedVendorFilter = CameraVendor.HIKVISION)
        assertEquals(1, filteredByHik.filteredDevices.size)
        assertEquals("AA:01", filteredByHik.filteredDevices.first().macAddress)

        val filteredByQuery = stateWithDevices.copy(searchQuery = "192.168.1.20")
        assertEquals(1, filteredByQuery.filteredDevices.size)
        assertEquals("AA:02", filteredByQuery.filteredDevices.first().macAddress)
    }

    @Test
    fun testSelectAndDismissAiming() {
        val vm = createViewModel()
        val device = DiscoveredDevice("AA:01", "192.168.1.10")

        vm.handleIntent(ScannerUiIntent.SelectDeviceForAiming(device))
        assertEquals(device, vm.uiState.value.selectedDeviceForAiming)

        vm.handleIntent(ScannerUiIntent.DismissAiming)
        assertNull(vm.uiState.value.selectedDeviceForAiming)
    }

    private fun createViewModel(): ScannerViewModel {
        val fakeLock =
            WifiLockManager {
                object : com.pilgrimscan.core.network.MulticastLockDelegate {
                    override val isHeld = false

                    override fun acquire() {}

                    override fun release() {}
                }
            }
        val resolver = NetworkInterfaceResolver()
        val coordinator =
            DiscoveryCoordinator(
                onvifClient = OnvifDiscoveryClient(fakeLock, resolver),
                sadpClient = SadpDiscoveryClient(fakeLock),
                dahuaSource = DahuaDiscoverySource(fakeLock),
                subnetScanner = SubnetScannerSource(),
            )
        return ScannerViewModel(coordinator, resolver, CredentialVault())
    }
}
