package com.pilgrimscan.feat.cloud.batch

import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

class BatchOnboardingCoordinator(
    private val bridge: CloudProvisioningBridge,
    private val deviceRunner: BatchDeviceRunner,
    private val concurrencyLimit: Int = 5,
) {
    suspend fun runAutoSyncBatch(
        devices: List<DiscoveredDevice>,
        customNames: Map<String, String> = emptyMap(),
        claimToken: String? = null,
        onUpdate: (Map<String, BatchCameraProgress>) -> Unit,
    ): Map<String, BatchCameraProgress> {
        val state = LinkedHashMap<String, BatchCameraProgress>(devices.size)
        val supported = mutableListOf<DiscoveredDevice>()
        for (device in devices) {
            if (ProvisioningCoordinator.supportsNativeRtmp(device.vendor)) {
                supported.add(device)
                state[device.macAddress] = BatchCameraProgress(device.macAddress, BatchCameraStep.SYNCING_CLOUD)
            } else {
                state[device.macAddress] =
                    BatchCameraProgress(device.macAddress, BatchCameraStep.FAILED_UNSUPPORTED_VENDOR, errorMessage = "No native RTMP")
            }
        }
        onUpdate(state.toMap())
        if (supported.isEmpty()) return state.toMap()

        val syncedPairs = syncMissingDevices(supported, customNames, claimToken, state, onUpdate)
        executeParallelPipeline(syncedPairs, state, onUpdate)
        return state.toMap()
    }

    suspend fun runMappedBatch(
        pairs: List<Pair<DiscoveredDevice, CloudDevice>>,
        onUpdate: (Map<String, BatchCameraProgress>) -> Unit,
    ): Map<String, BatchCameraProgress> {
        val state = LinkedHashMap<String, BatchCameraProgress>(pairs.size)
        val runnable = mutableListOf<Pair<DiscoveredDevice, CloudDevice>>()
        for ((device, cloudDevice) in pairs) {
            if (ProvisioningCoordinator.supportsNativeRtmp(device.vendor)) {
                runnable.add(device to cloudDevice)
                state[device.macAddress] = BatchCameraProgress(device.macAddress, BatchCameraStep.QUEUED, cloudDevice)
            } else {
                state[device.macAddress] =
                    BatchCameraProgress(device.macAddress, BatchCameraStep.FAILED_UNSUPPORTED_VENDOR, cloudDevice, "No native RTMP")
            }
        }
        onUpdate(state.toMap())
        executeParallelPipeline(runnable, state, onUpdate)
        return state.toMap()
    }

    suspend fun retryFailed(
        currentState: Map<String, BatchCameraProgress>,
        devicesByMac: Map<String, DiscoveredDevice>,
        customNames: Map<String, String> = emptyMap(),
        claimToken: String? = null,
        onUpdate: (Map<String, BatchCameraProgress>) -> Unit,
    ): Map<String, BatchCameraProgress> {
        val state = LinkedHashMap(currentState)
        val retryWithExistingCloud = mutableListOf<Pair<DiscoveredDevice, CloudDevice>>()
        val retryNeedingSync = mutableListOf<DiscoveredDevice>()

        for ((mac, progress) in currentState) {
            if (!progress.step.isFailure) continue
            val device = devicesByMac[mac] ?: continue
            if (!ProvisioningCoordinator.supportsNativeRtmp(device.vendor)) continue
            val existingCloud = progress.cloudDevice
            if (existingCloud != null) {
                state[mac] = progress.copy(step = BatchCameraStep.QUEUED, errorMessage = null)
                retryWithExistingCloud.add(device to existingCloud)
            } else {
                state[mac] = progress.copy(step = BatchCameraStep.SYNCING_CLOUD, errorMessage = null)
                retryNeedingSync.add(device)
            }
        }
        onUpdate(state.toMap())

        val syncedPairs =
            if (retryNeedingSync.isNotEmpty()) {
                syncMissingDevices(retryNeedingSync, customNames, claimToken, state, onUpdate)
            } else {
                emptyList()
            }

        executeParallelPipeline(retryWithExistingCloud + syncedPairs, state, onUpdate)
        return state.toMap()
    }

    private suspend fun syncMissingDevices(
        devices: List<DiscoveredDevice>,
        customNames: Map<String, String>,
        claimToken: String?,
        state: MutableMap<String, BatchCameraProgress>,
        onUpdate: (Map<String, BatchCameraProgress>) -> Unit,
    ): List<Pair<DiscoveredDevice, CloudDevice>> {
        val syncResult = bridge.syncBatch(devices, customNames, claimToken)
        val response =
            syncResult.getOrElse { err ->
                for (device in devices) {
                    state[device.macAddress] =
                        BatchCameraProgress(device.macAddress, BatchCameraStep.FAILED_CLOUD_SYNC, errorMessage = err.message ?: "Sync failed")
                }
                onUpdate(state.toMap())
                return emptyList()
            }

        val pairs = mutableListOf<Pair<DiscoveredDevice, CloudDevice>>()
        val usedIndices = HashSet<Int>()
        for ((index, device) in devices.withIndex()) {
            val matchedIndex = findCloudDeviceIndex(device, response.devices, usedIndices, index)
            val cloudDevice = matchedIndex?.let { response.devices[it] }
            if (matchedIndex != null && cloudDevice != null) {
                usedIndices.add(matchedIndex)
                state[device.macAddress] = BatchCameraProgress(device.macAddress, BatchCameraStep.QUEUED, cloudDevice)
                pairs.add(device to cloudDevice)
            } else {
                state[device.macAddress] =
                    BatchCameraProgress(device.macAddress, BatchCameraStep.FAILED_CLOUD_SYNC, errorMessage = "Missing cloud device mapping")
            }
        }
        onUpdate(state.toMap())
        return pairs
    }

    private suspend fun executeParallelPipeline(
        pairs: List<Pair<DiscoveredDevice, CloudDevice>>,
        state: MutableMap<String, BatchCameraProgress>,
        onUpdate: (Map<String, BatchCameraProgress>) -> Unit,
    ) {
        if (pairs.isEmpty()) return
        val semaphore = Semaphore(concurrencyLimit.coerceAtLeast(1))
        val mutex = Mutex()
        supervisorScope {
            pairs.map { (device, cloudDevice) ->
                async {
                    semaphore.withPermit {
                        deviceRunner.execute(device, cloudDevice) { step, error ->
                            mutex.withLock {
                                state[device.macAddress] = BatchCameraProgress(device.macAddress, step, cloudDevice, error)
                                onUpdate(state.toMap())
                            }
                        }
                    }
                }
            }.awaitAll()
        }
    }

    private fun findCloudDeviceIndex(
        device: DiscoveredDevice,
        cloudDevices: List<CloudDevice>,
        used: Set<Int>,
        preferredIndex: Int,
    ): Int? {
        val devKey = (device.serialNumber?.takeIf { it.isNotBlank() } ?: device.macAddress).uppercase()
        val bySerial = cloudDevices.indexOfFirst { it.serialNumber?.uppercase() == devKey }.takeIf { it >= 0 && it !in used }
        if (bySerial != null) return bySerial
        return if (preferredIndex in cloudDevices.indices && preferredIndex !in used) preferredIndex else null
    }
}
