package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun BatchSlotToolbar(
    slotsCount: Int,
    isLoading: Boolean,
    errorMessage: String?,
    onLoadSlots: () -> Unit,
    onAutoMatch: () -> Unit,
) {
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SlotToolbarChip(
            label = stringResource(R.string.batch_load_slots),
            isLoading = isLoading,
            enabled = !isLoading,
            modifier = Modifier.weight(1f),
            onClick = onLoadSlots,
        )
        SlotToolbarChip(
            label = stringResource(R.string.batch_auto_match),
            isLoading = false,
            enabled = slotsCount > 0,
            modifier = Modifier.weight(1f),
            onClick = onAutoMatch,
        )
    }
    Spacer(modifier = Modifier.height(6.dp))
    when {
        !errorMessage.isNullOrBlank() ->
            Text(errorMessage, color = PilgrimStatusAlert, fontSize = 11.5.sp)
        slotsCount > 0 ->
            Text(stringResource(R.string.batch_slots_found, slotsCount), color = PilgrimDotLive, fontSize = 11.5.sp)
        !isLoading ->
            Text(stringResource(R.string.batch_no_slots), color = PilgrimTextSec, fontSize = 11.5.sp)
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun SlotToolbarChip(
    label: String,
    isLoading: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PilgrimVoidBg)
                .border(BorderStroke(1.dp, PilgrimBorder), RoundedCornerShape(8.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = PilgrimTextWhite, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
        } else {
            Text(
                text = label,
                color = if (enabled) PilgrimTextWhite else PilgrimTextSec,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
