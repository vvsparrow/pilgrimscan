package com.pilgrimscan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimInputBg
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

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
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.provision_stream),
                    color = PilgrimTextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${device.vendor.displayName} - ${device.ipAddress}",
                    color = CyberCyan,
                    fontSize = 13.sp,
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StreamPreset.ALL_PRESETS) { preset ->
                        FilterChip(
                            selected = selectedPreset == preset.type,
                            onClick = { selectedPreset = preset.type },
                            label = { Text(preset.type.displayName, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PilgrimStatusGreen.copy(alpha = 0.2f),
                                selectedLabelColor = PilgrimStatusGreen,
                                containerColor = PilgrimInputBg,
                                labelColor = PilgrimTextSec,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedPreset == PresetType.CUSTOM) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text(stringResource(R.string.custom_rtmp_url)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors(),
                    )
                } else {
                    OutlinedTextField(
                        value = streamKey,
                        onValueChange = { streamKey = it },
                        label = { Text(stringResource(R.string.stream_key)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors(),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(stringResource(R.string.close))
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = {
                            val preset = StreamPreset.ALL_PRESETS.first { it.type == selectedPreset }
                            val target = if (selectedPreset == PresetType.CUSTOM) {
                                RtmpUrlParser.parse(customUrl)
                            } else {
                                preset.buildTarget(streamKey)
                            }
                            if (target != null) {
                                onInject(target)
                            }
                        },
                        enabled = !isProvisioning,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PilgrimStatusGreen),
                    ) {
                        if (isProvisioning) {
                            CircularProgressIndicator(color = PilgrimSurface, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = stringResource(R.string.provision_stream),
                                color = PilgrimSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PilgrimTextWhite,
    unfocusedTextColor = PilgrimTextWhite,
    focusedBorderColor = PilgrimBorderHover,
    unfocusedBorderColor = PilgrimBorder,
    focusedContainerColor = PilgrimInputBg,
    unfocusedContainerColor = PilgrimInputBg,
)
