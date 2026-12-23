package com.pilgrimscan.feat.cloud.batch

import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

data class VisualSlotMappingState(
    val devices: List<DiscoveredDevice> = emptyList(),
    val allSlots: List<CloudDevice> = emptyList(),
    val assignments: Map<String, CloudDevice> = emptyMap(),
) {
    val availableSlots: List<CloudDevice>
        get() {
            val usedIds = assignments.values.mapTo(HashSet()) { it.id }
            return allSlots.filter { it.id !in usedIds }
        }

    fun assign(deviceMac: String, slot: CloudDevice): VisualSlotMappingState {
        val cleaned = assignments.filterValues { it.id != slot.id }
        return copy(assignments = cleaned + (deviceMac to slot))
    }

    fun unassign(deviceMac: String): VisualSlotMappingState =
        copy(assignments = assignments - deviceMac)

    fun autoMatch(): VisualSlotMappingState {
        var nextState = this
        for (device in devices) {
            if (nextState.assignments.containsKey(device.macAddress)) continue
            val candidate = findMatchingSlot(device, nextState.availableSlots) ?: continue
            nextState = nextState.assign(device.macAddress, candidate)
        }
        return nextState
    }

    fun pairedEntries(): List<Pair<DiscoveredDevice, CloudDevice>> =
        devices.mapNotNull { device ->
            val slot = assignments[device.macAddress] ?: return@mapNotNull null
            device to slot
        }

    private fun findMatchingSlot(
        device: DiscoveredDevice,
        freeSlots: List<CloudDevice>,
    ): CloudDevice? {
        val normalizedMac = normalizeIdentifier(device.macAddress)
        val normalizedSerial = device.serialNumber?.let(::normalizeIdentifier)
        return freeSlots.firstOrNull { slot ->
            val slotSerial = slot.serialNumber?.let(::normalizeIdentifier) ?: return@firstOrNull false
            slotSerial == normalizedMac || (normalizedSerial != null && slotSerial == normalizedSerial)
        }
    }

    private fun normalizeIdentifier(raw: String): String =
        raw.trim().replace("-", ":").uppercase()
}
