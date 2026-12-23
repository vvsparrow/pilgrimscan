package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.provision.preset.PresetType
import com.pilgrimscan.feat.provision.preset.StreamPreset
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimTextMuted
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun CloudProvisionBody(
    isCloudReady: Boolean,
    isProvisioning: Boolean,
    cameraName: String,
    rtmpUrlInput: String,
    onCameraNameChange: (String) -> Unit,
    onRtmpUrlChange: (String) -> Unit,
    onOneTapCloud: (String?) -> Unit,
) {
    if (isCloudReady) {
        OutlinedTextField(
            value = cameraName,
            onValueChange = onCameraNameChange,
            label = { Text(stringResource(R.string.cloud_camera_name_optional), color = PilgrimTextSec) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = provisionFieldColors(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onOneTapCloud(cameraName.trim().ifBlank { null }) },
            enabled = !isProvisioning,
            modifier = Modifier.fillMaxWidth().height(42.dp),
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, PilgrimBorderHover),
            colors = ButtonDefaults.buttonColors(containerColor = PilgrimBorder, contentColor = PilgrimTextWhite),
        ) {
            Text(stringResource(R.string.cloud_one_tap_push), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(stringResource(R.string.cloud_guest_divider), color = PilgrimTextMuted, fontSize = 11.5.sp)
        Spacer(modifier = Modifier.height(8.dp))
    }

    OutlinedTextField(
        value = rtmpUrlInput,
        onValueChange = onRtmpUrlChange,
        label = { Text(stringResource(R.string.custom_rtmp_url), color = PilgrimTextSec) },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = provisionFieldColors(),
    )
}

@Composable
fun DirectRtmpProvisionBody(
    directPresets: List<StreamPreset>,
    selectedPreset: PresetType,
    streamKey: String,
    rtmpUrlInput: String,
    onSelectPreset: (PresetType) -> Unit,
    onStreamKeyChange: (String) -> Unit,
    onRtmpUrlChange: (String) -> Unit,
    chipContent: @Composable (label: String, selected: Boolean, onClick: () -> Unit) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(directPresets) { preset ->
            chipContent(preset.type.displayName, selectedPreset == preset.type) {
                onSelectPreset(preset.type)
            }
        }
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = if (selectedPreset == PresetType.CUSTOM) rtmpUrlInput else streamKey,
        onValueChange = { if (selectedPreset == PresetType.CUSTOM) onRtmpUrlChange(it) else onStreamKeyChange(it) },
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
