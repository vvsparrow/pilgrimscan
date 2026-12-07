package com.pilgrimscan.feat.discovery.fallback

import java.io.BufferedReader
import java.io.File
import java.io.Reader

class ArpTableReader(
    private val arpFilePath: String = DEFAULT_ARP_PATH,
) {
    fun readArpTable(): Map<String, String> {
        val file = File(arpFilePath)
        if (!file.exists() || !file.canRead()) {
            return emptyMap()
        }
        return parseArp(file.bufferedReader())
    }

    fun parseArp(reader: Reader): Map<String, String> {
        val bufferedReader = (reader as? BufferedReader) ?: BufferedReader(reader)
        val ipToMac = mutableMapOf<String, String>()

        bufferedReader.useLines { lines ->
            lines.drop(1).forEach { line ->
                val tokens = line.trim().split("\\s+".toRegex())
                if (tokens.size >= 4) {
                    val ip = tokens[0]
                    val flags = tokens[2]
                    val mac = tokens[3]

                    if (isValidEntry(flags, mac)) {
                        ipToMac[ip] = mac.replace("-", ":").uppercase()
                    }
                }
            }
        }
        return ipToMac
    }

    fun findMacForIp(targetIp: String): String? = readArpTable()[targetIp]

    private fun isValidEntry(
        flags: String,
        mac: String,
    ): Boolean {
        if (flags == "0x0" || flags == "0x00") return false
        if (mac.equals(INCOMPLETE_MAC, ignoreCase = true)) return false
        return MAC_REGEX.matches(mac)
    }

    companion object {
        const val DEFAULT_ARP_PATH = "/proc/net/arp"
        private const val INCOMPLETE_MAC = "00:00:00:00:00:00"
        private val MAC_REGEX = "^([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})$".toRegex()
    }
}
