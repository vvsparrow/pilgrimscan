package com.pilgrimscan.feat.cloud.batch

import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualSlotMapperTest {
    private val camA = DiscoveredDevice("AA:BB:CC:00:00:01", "192.168.1.10", vendor = CameraVendor.HIKVISION, serialNumber = "SN-HIK-001")
    private val camB = DiscoveredDevice("AA:BB:CC:00:00:02", "192.168.1.11", vendor = CameraVendor.DAHUA)
    private val slot1 = CloudDevice("s1", "Gate", serialNumber = "SN-HIK-001", streamPath = "live/s1", streamUrl = "rtmp://media.pilgrimcloud.ru/live/s1?key=1")
    private val slot2 = CloudDevice("s2", "Cashier", serialNumber = "aa-bb-cc-00-00-02", streamPath = "live/s2", streamUrl = "rtmp://media.pilgrimcloud.ru/live/s2?key=2")
    private val slot3 = CloudDevice("s3", "Dock", serialNumber = null, streamPath = "live/s3", streamUrl = "rtmp://media.pilgrimcloud.ru/live/s3?key=3")

    @Test
    fun testAssignRemovesSlotFromAvailablePoolAndPreventsDuplicates() {
        val initial = VisualSlotMappingState(listOf(camA, camB), listOf(slot1, slot2, slot3))
        val afterFirst = initial.assign(camA.macAddress, slot1)

        assertEquals(2, afterFirst.availableSlots.size)
        assertTrue(afterFirst.availableSlots.none { it.id == "s1" })

        val reassigned = afterFirst.assign(camB.macAddress, slot1)
        assertEquals(1, reassigned.pairedEntries().size)
        assertEquals(camB.macAddress, reassigned.pairedEntries().first().first.macAddress)
        assertEquals("s1", reassigned.pairedEntries().first().second.id)
    }

    @Test
    fun testAutoMatchPairsBySerialAndNormalizedMac() {
        val initial = VisualSlotMappingState(listOf(camA, camB), listOf(slot1, slot2, slot3))
        val matched = initial.autoMatch()

        assertEquals(2, matched.assignments.size)
        assertEquals("s1", matched.assignments[camA.macAddress]?.id)
        assertEquals("s2", matched.assignments[camB.macAddress]?.id)
        assertEquals(listOf(slot3), matched.availableSlots)
    }

    @Test
    fun testUnassignRestoresSlotToPool() {
        val state = VisualSlotMappingState(listOf(camA), listOf(slot1)).assign(camA.macAddress, slot1).unassign(camA.macAddress)
        assertTrue(state.assignments.isEmpty())
        assertEquals(listOf(slot1), state.availableSlots)
    }
}
