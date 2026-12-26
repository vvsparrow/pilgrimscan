package com.pilgrimscan.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.qr.QrParsedPayload
import com.pilgrimscan.feat.cloud.qr.QrScannerClient
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser
import com.pilgrimscan.feat.provision.preset.PresetType
import com.pilgrimscan.feat.provision.preset.StreamPreset
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimStatusWarning
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

private enum class ProvisionDestinationMode { PILGRIM_CLOUD, DIRECT_RTMP }

@Composable
fun ProvisionDialog(
    device: DiscoveredDevice,
    isProvisioning: Boolean,
    isCloudReady: Boolean,
    qrScannerClient: QrScannerClient,
    onInject: (target: RtmpTarget) -> Unit,
    onOneTapCloud: (customName: String?) -> Unit,
    onClaimTokenScanned: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val supportsNativeRtmp = remember(device.vendor) { ProvisioningCoordinator.supportsNativeRtmp(device.vendor) }
    var mode by remember { mutableStateOf(ProvisionDestinationMode.PILGRIM_CLOUD) }
    val directPresets = remember { StreamPreset.ALL_PRESETS.filter { it.type != PresetType.PILGRIM_CLOUD } }
    var selectedDirectPreset by remember { mutableStateOf(PresetType.YOUTUBE_LIVE) }
    var streamKey by remember { mutableStateOf("") }
    var rtmpUrlInput by remember { mutableStateOf("") }
    var cameraName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(stringResource(R.string.provision_stream), color = PilgrimTextWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${device.vendor.displayName} · ${device.ipAddress}", color = PilgrimTextSec, fontSize = 12.5.sp)
                Spacer(modifier = Modifier.height(12.dp))

                if (!supportsNativeRtmp) {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .background(PilgrimVoidBg)
                            .border(BorderStroke(1.dp, PilgrimStatusWarning.copy(alpha = 0.45f)), RoundedCornerShape(9.dp))
                            .padding(10.dp),
                    ) {
                        Text(stringResource(R.string.rtmp_unsupported_vendor), color = PilgrimStatusWarning, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeTabChip(
                        label = stringResource(R.string.rtmp_mode_cloud),
                        selected = mode == ProvisionDestinationMode.PILGRIM_CLOUD,
                        modifier = Modifier.weight(1f),
                        onClick = { mode = ProvisionDestinationMode.PILGRIM_CLOUD },
                    )
                    ModeTabChip(
                        label = stringResource(R.string.rtmp_mode_direct),
                        selected = mode == ProvisionDestinationMode.DIRECT_RTMP,
                        modifier = Modifier.weight(1f),
                        onClick = { mode = ProvisionDestinationMode.DIRECT_RTMP },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (mode == ProvisionDestinationMode.PILGRIM_CLOUD) {
                    CloudProvisionBody(
                        isCloudReady = isCloudReady,
                        isProvisioning = isProvisioning || !supportsNativeRtmp,
                        cameraName = cameraName,
                        rtmpUrlInput = rtmpUrlInput,
                        onCameraNameChange = { cameraName = it },
                        onRtmpUrlChange = { rtmpUrlInput = it },
                        onOneTapCloud = onOneTapCloud,
                    )
                } else {
                    DirectRtmpProvisionBody(
                        directPresets = directPresets,
                        selectedPreset = selectedDirectPreset,
                        streamKey = streamKey,
                        rtmpUrlInput = rtmpUrlInput,
                        onSelectPreset = { selectedDirectPreset = it },
                        onStreamKeyChange = { streamKey = it },
                        onRtmpUrlChange = { rtmpUrlInput = it },
                        chipContent = { label, selected, onClick ->
                            ModeTabChip(label = label, selected = selected, onClick = onClick)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                ProvisionQrActionsRow(
                    qrScannerClient = qrScannerClient,
                    onPayloadParsed = { parsed ->
                        when (parsed) {
                            is QrParsedPayload.RtmpUrl -> {
                                rtmpUrlInput = parsed.target.rawUrl
                                if (mode == ProvisionDestinationMode.DIRECT_RTMP) {
                                    selectedDirectPreset = PresetType.CUSTOM
                                }
                            }
                            is QrParsedPayload.ClaimToken -> {
                                mode = ProvisionDestinationMode.PILGRIM_CLOUD
                                onClaimTokenScanned(parsed.token)
                                Toast.makeText(context, context.getString(R.string.claim_token_active), Toast.LENGTH_SHORT).show()
                            }
                            is QrParsedPayload.Invalid -> Unit
                        }
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))

                ProvisionDialogActions(
                    isProvisioning = isProvisioning,
                    confirmEnabled = supportsNativeRtmp,
                    onDismiss = onDismiss,
                    onConfirm = {
                        val target = if (mode == ProvisionDestinationMode.PILGRIM_CLOUD || selectedDirectPreset == PresetType.CUSTOM) {
                            RtmpUrlParser.parse(rtmpUrlInput)
                        } else {
                            directPresets.first { it.type == selectedDirectPreset }.buildTarget(streamKey)
                        }
                        if (target != null) onInject(target)
                    },
                )
            }
        }
    }
}
