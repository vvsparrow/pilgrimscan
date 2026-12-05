package com.pilgrimscan.core.network

import com.pilgrimscan.core.network.model.NetworkSubnetInfo
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

class NetworkInterfaceResolver {
    fun resolveActiveSubnet(): NetworkSubnetInfo? {
        val interfaces =
            runCatching {
                Collections.list(NetworkInterface.getNetworkInterfaces())
            }.getOrNull() ?: return null

        return interfaces
            .filter { it.isUp && !it.isLoopback && !it.isPointToPoint }
            .sortedByDescending { it.name.startsWith("wlan") }
            .firstNotNullOfOrNull { iface ->
                iface.interfaceAddresses
                    .filter { it.address is Inet4Address && it.broadcast != null }
                    .mapNotNull { ifaceAddr ->
                        val ip = ifaceAddr.address as? Inet4Address ?: return@mapNotNull null
                        val prefix = ifaceAddr.networkPrefixLength
                        if (prefix <= 0 || prefix > 32) return@mapNotNull null
                        val broadcast =
                            ifaceAddr.broadcast as? Inet4Address
                                ?: NetworkSubnetInfo.calculateBroadcastAddress(ip, prefix)
                        val network = NetworkSubnetInfo.calculateNetworkAddress(ip, prefix)
                        NetworkSubnetInfo(
                            interfaceName = iface.name,
                            ipAddress = ip,
                            prefixLength = prefix,
                            networkAddress = network,
                            broadcastAddress = broadcast,
                        )
                    }.firstOrNull()
            }
    }
}
