package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun ModeTabChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) PilgrimBorder else PilgrimVoidBg)
                .border(BorderStroke(1.dp, if (selected) PilgrimBorderHover else PilgrimBorder), RoundedCornerShape(9.dp))
                .clickable(role = Role.Tab, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) PilgrimTextWhite else PilgrimTextSec,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
fun ProvisionDialogActions(
    isProvisioning: Boolean,
    confirmEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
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
            onClick = onConfirm,
            enabled = !isProvisioning && confirmEnabled,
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
