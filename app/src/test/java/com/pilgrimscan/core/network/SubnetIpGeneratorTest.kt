package com.pilgrimscan.core.network

import com.pilgrimscan.core.network.model.NetworkSubnetInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress

class SubnetIpGeneratorTest {
    @Test
    fun givenSlash24_whenGenerateIps_thenReturns254Hosts() {
        val subnet = createSubnet("192.168.1.50", 24)
        val ips = SubnetIpGenerator.generateIps(subnet)
        assertEquals(254, ips.size)
        assertEquals("192.168.1.1", ips.first())
        assertEquals("192.168.1.254", ips.last())
    }

    @Test
    fun givenSlash23_whenGenerateIps_thenReturns510Hosts() {
        val subnet = createSubnet("10.0.1.42", 23)
        val ips = SubnetIpGenerator.generateIps(subnet)
        assertEquals(510, ips.size)
        assertEquals("10.0.0.1", ips.first())
        assertEquals("10.0.1.254", ips.last())
        assertTrue(ips.contains("10.0.0.255"))
        assertTrue(ips.contains("10.0.1.0"))
    }

    @Test
    fun givenSlash22_whenGenerateIps_thenReturns1022Hosts() {
        val subnet = createSubnet("172.16.2.10", 22)
        val ips = SubnetIpGenerator.generateIps(subnet)
        assertEquals(1022, ips.size)
        assertEquals("172.16.0.1", ips.first())
        assertEquals("172.16.3.254", ips.last())
    }

    @Test
    fun givenSlash25_whenGenerateIps_thenReturns126Hosts() {
        val subnet = createSubnet("192.168.10.200", 25)
        val ips = SubnetIpGenerator.generateIps(subnet)
        assertEquals(126, ips.size)
        assertEquals("192.168.10.129", ips.first())
        assertEquals("192.168.10.254", ips.last())
    }

    @Test
    fun givenSlash30_whenGenerateIps_thenReturns2Hosts() {
        val subnet = createSubnet("10.10.10.1", 30)
        val ips = SubnetIpGenerator.generateIps(subnet)
        assertEquals(listOf("10.10.10.1", "10.10.10.2"), ips)
    }

    @Test
    fun givenSlash31_whenGenerateIps_thenReturnsEmpty() {
        val subnet = createSubnet("10.10.10.0", 31)
        assertTrue(SubnetIpGenerator.generateIps(subnet).isEmpty())
    }

    @Test
    fun givenSlash16_whenGenerateIps_thenFallsBackToLocalSlash24() {
        val subnet = createSubnet("10.20.30.40", 16)
        val ips = SubnetIpGenerator.generateIps(subnet)
        assertEquals(254, ips.size)
        assertEquals("10.20.30.1", ips.first())
        assertEquals("10.20.30.254", ips.last())
    }

    private fun createSubnet(
        hostIp: String,
        prefix: Short,
    ): NetworkSubnetInfo {
        val ip = InetAddress.getByName(hostIp) as Inet4Address
        return NetworkSubnetInfo(
            interfaceName = "wlan0",
            ipAddress = ip,
            prefixLength = prefix,
            networkAddress = NetworkSubnetInfo.calculateNetworkAddress(ip, prefix),
            broadcastAddress = NetworkSubnetInfo.calculateBroadcastAddress(ip, prefix),
        )
    }
}
