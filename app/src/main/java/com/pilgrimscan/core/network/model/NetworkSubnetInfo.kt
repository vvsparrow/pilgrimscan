package com.pilgrimscan.core.network.model

import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer

data class NetworkSubnetInfo(
    val interfaceName: String,
    val ipAddress: Inet4Address,
    val prefixLength: Short,
    val networkAddress: Inet4Address,
    val broadcastAddress: Inet4Address,
) {
    val subnetMask: Inet4Address by lazy {
        calculateSubnetMask(prefixLength)
    }

    val hostCount: Long by lazy {
        if (prefixLength >= 31) 0L else (1L shl (32 - prefixLength)) - 2L
    }

    companion object {
        fun calculateSubnetMask(prefix: Short): Inet4Address {
            val maskInt = if (prefix == 0.toShort()) 0 else (-1 shl (32 - prefix))
            val bytes = ByteBuffer.allocate(4).putInt(maskInt).array()
            return InetAddress.getByAddress(bytes) as Inet4Address
        }

        fun calculateNetworkAddress(
            ip: Inet4Address,
            prefix: Short,
        ): Inet4Address {
            val ipInt = ByteBuffer.wrap(ip.address).int
            val maskInt = if (prefix == 0.toShort()) 0 else (-1 shl (32 - prefix))
            val networkInt = ipInt and maskInt
            val bytes = ByteBuffer.allocate(4).putInt(networkInt).array()
            return InetAddress.getByAddress(bytes) as Inet4Address
        }

        fun calculateBroadcastAddress(
            ip: Inet4Address,
            prefix: Short,
        ): Inet4Address {
            val ipInt = ByteBuffer.wrap(ip.address).int
            val maskInt = if (prefix == 0.toShort()) 0 else (-1 shl (32 - prefix))
            val broadcastInt = ipInt or maskInt.inv()
            val bytes = ByteBuffer.allocate(4).putInt(broadcastInt).array()
            return InetAddress.getByAddress(bytes) as Inet4Address
        }
    }
}
