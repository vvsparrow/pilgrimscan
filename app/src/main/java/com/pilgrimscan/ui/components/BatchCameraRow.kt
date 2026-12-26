package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.batch.BatchCameraProgress
import com.pilgrimscan.feat.cloud.batch.BatchCameraStep
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.ui.model.BatchOnboardingTab
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimMenuSurface
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimTextMuted
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun BatchCameraRow(
    device: DiscoveredDevice,
    tab: BatchOnboardingTab,
    customName: String,
    snapshotUrl: String?,
    credentialsRevision: Long,
    imageLoader: ImageLoader,
    progress: BatchCameraProgress?,
    assignedSlot: CloudDevice?,
    availableSlots: List<CloudDevice>,
    onNameChange: (String) -> Unit,
    onAssignSlot: (CloudDevice) -> Unit,
    onUnassignSlot: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(PilgrimVoidBg)
                .border(BorderStroke(1.dp, PilgrimBorder), RoundedCornerShape(10.dp))
                .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.size(width = 80.dp, height = 45.dp).clip(RoundedCornerShape(6.dp)).background(PilgrimMenuSurface),
                contentAlignment = Alignment.Center,
            ) {
                CameraSnapshotPlaceholder(device = device)
                if (!snapshotUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(snapshotUrl).memoryCacheKey("$snapshotUrl#$credentialsRevision").build(),
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatDeviceHudTitle(device),
                    color = PilgrimTextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(device.ipAddress, color = PilgrimTextSec, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(formatMacTail(device.macAddress), color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                if (progress != null) {
                    val pres = progress.step.toPresentation()
                    Text(stringResource(pres.labelRes), color = pres.color, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    val showDetail =
                        progress.step == BatchCameraStep.FAILED_NETWORK ||
                            progress.step == BatchCameraStep.FAILED_CODEC_PROFILE ||
                            progress.step == BatchCameraStep.FAILED_CLOUD_SYNC
                    if (showDetail && !progress.errorMessage.isNullOrBlank()) {
                        Text(progress.errorMessage, color = PilgrimStatusAlert, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (tab == BatchOnboardingTab.AUTO_SYNC) {
            OutlinedTextField(
                value = customName,
                onValueChange = onNameChange,
                placeholder = { Text(stringResource(R.string.cloud_camera_name_optional), color = PilgrimTextMuted, fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PilgrimTextWhite,
                    unfocusedTextColor = PilgrimTextWhite,
                    focusedBorderColor = PilgrimBorderHover,
                    unfocusedBorderColor = PilgrimBorder,
                    focusedContainerColor = PilgrimMenuSurface,
                    unfocusedContainerColor = PilgrimMenuSurface,
                ),
            )
        } else {
            BatchSlotSelector(
                assignedSlot = assignedSlot,
                availableSlots = availableSlots,
                onAssignSlot = onAssignSlot,
                onUnassignSlot = onUnassignSlot,
            )
        }
    }
}
