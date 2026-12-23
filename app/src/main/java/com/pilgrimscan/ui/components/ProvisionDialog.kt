package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser
import com.pilgrimscan.feat.provision.preset.PresetType
import com.pilgrimscan.feat.provision.preset.StreamPreset
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun ProvisionDialog(
    device: DiscoveredDevice,
    isProvisioning: Boolean,
    onInject: (target: RtmpTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPreset by remember { mutableStateOf(PresetType.PILGRIM_CLOUD) }
    var streamKey by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("rtmp://") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.provision_stream),
                    color = PilgrimTextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${device.vendor.displayName} · ${device.ipAddress}",
                    color = PilgrimTextSec,
                    fontSize = 12.5.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StreamPreset.ALL_PRESETS) { preset ->
                        val active = selectedPreset == preset.type
                        Box(
                            modifier =
                                Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) PilgrimBorder else PilgrimVoidBg)
                                    .border(BorderStroke(1.dp, if (active) PilgrimBorderHover else PilgrimBorder), RoundedCornerShape(9.dp))
                                    .clickable(role = Role.Tab) { selectedPreset = preset.type }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = preset.type.displayName,
                                color = if (active) PilgrimTextWhite else PilgrimTextSec,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = if (selectedPreset == PresetType.CUSTOM) customUrl else streamKey,
                    onValueChange = { if (selectedPreset == PresetType.CUSTOM) customUrl = it else streamKey = it },
                    label = {
                        Text(
                            stringResource(if (selectedPreset == PresetType.CUSTOM) R.string.custom_rtmp_url else R.string.stream_key),
                            color = PilgrimTextSec,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = provisionFieldColors(),
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, PilgrimBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PilgrimTextSec),
                    ) {
                        Text(stringResource(R.string.close), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = {
                            val preset = StreamPreset.ALL_PRESETS.first { it.type == selectedPreset }
                            val target =
                                if (selectedPreset == PresetType.CUSTOM) RtmpUrlParser.parse(customUrl) else preset.buildTarget(streamKey)
                            if (target != null) onInject(target)
                        },
                        enabled = !isProvisioning,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, PilgrimBorderHover),
                        colors = ButtonDefaults.buttonColors(containerColor = PilgrimBorder, contentColor = PilgrimTextWhite),
                    ) {
                        if (isProvisioning) {
                            CircularProgressIndicator(color = PilgrimTextWhite, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Text(stringResource(R.string.provision_stream), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun provisionFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PilgrimTextWhite,
    unfocusedTextColor = PilgrimTextWhite,
    focusedBorderColor = PilgrimBorderHover,
    unfocusedBorderColor = PilgrimBorder,
    focusedContainerColor = PilgrimVoidBg,
    unfocusedContainerColor = PilgrimVoidBg,
    cursorColor = PilgrimTextWhite,
)
