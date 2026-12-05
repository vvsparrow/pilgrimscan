package com.pilgrimscan.core.network

import com.pilgrimscan.core.network.model.NetworkSubnetInfo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress

class NetworkSubnetTest {
    @Test
    fun testSubnetMaskCalculationForStandard24Prefix() {
        val mask = NetworkSubnetInfo.calculateSubnetMask(24)
        assertEquals("255.255.255.0", mask.hostAddress)
    }

    @Test
    fun testSubnetMaskCalculationForNonStandardPrefixes() {
        assertEquals("255.255.0.0", NetworkSubnetInfo.calculateSubnetMask(16).hostAddress)
        assertEquals("255.255.255.128", NetworkSubnetInfo.calculateSubnetMask(25).hostAddress)
        assertEquals("255.255.255.252", NetworkSubnetInfo.calculateSubnetMask(30).hostAddress)
    }

    @Test
    fun testNetworkAddressCalculation() {
        val ip = InetAddress.getByName("192.168.1.150") as Inet4Address
        val network = NetworkSubnetInfo.calculateNetworkAddress(ip, 24)
        assertEquals("192.168.1.0", network.hostAddress)
    }

    @Test
    fun testBroadcastAddressCalculation() {
        val ip = InetAddress.getByName("192.168.1.150") as Inet4Address
        val broadcast = NetworkSubnetInfo.calculateBroadcastAddress(ip, 24)
        assertEquals("192.168.1.255", broadcast.hostAddress)
    }

    @Test
    fun testHostCountCalculation() {
        val ip = InetAddress.getByName("10.0.0.45") as Inet4Address
        val network = InetAddress.getByName("10.0.0.0") as Inet4Address
        val broadcast = InetAddress.getByName("10.0.0.255") as Inet4Address
        val subnet =
            NetworkSubnetInfo(
                interfaceName = "wlan0",
                ipAddress = ip,
                prefixLength = 24,
                networkAddress = network,
                broadcastAddress = broadcast,
            )
        assertEquals(254L, subnet.hostCount)
    }
}
