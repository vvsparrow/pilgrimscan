package com.pilgrimscan.core.network

import com.pilgrimscan.core.network.model.NetworkSubnetInfo
import java.net.InetAddress
import java.nio.ByteBuffer

object SubnetIpGenerator {
    private const val MIN_FULL_SCAN_PREFIX: Short = 22
    private const val FALLBACK_PREFIX: Short = 24
    private const val MAX_SCANNABLE_PREFIX: Short = 30

    fun generateIps(subnet: NetworkSubnetInfo): List<String> {
        val prefix = subnet.prefixLength
        if (prefix > MAX_SCANNABLE_PREFIX || prefix <= 0) {
            return emptyList()
        }

        val effectivePrefix = if (prefix < MIN_FULL_SCAN_PREFIX) FALLBACK_PREFIX else prefix
        val effectiveNetwork =
            if (effectivePrefix != prefix) {
                NetworkSubnetInfo.calculateNetworkAddress(subnet.ipAddress, effectivePrefix)
            } else {
                subnet.networkAddress
            }

        val networkInt = ByteBuffer.wrap(effectiveNetwork.address).int
        val hostBits = 32 - effectivePrefix
        val totalAddresses = 1L shl hostBits
        if (totalAddresses <= 2L) return emptyList()

        val ips = ArrayList<String>((totalAddresses - 2L).toInt())
        for (offset in 1L until (totalAddresses - 1L)) {
            val hostInt = networkInt or offset.toInt()
            val bytes = ByteBuffer.allocate(4).putInt(hostInt).array()
            ips.add(InetAddress.getByAddress(bytes).hostAddress ?: continue)
        }
        return ips
    }
}
