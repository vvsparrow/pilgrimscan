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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimMenuSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun BatchSlotSelector(
    assignedSlot: CloudDevice?,
    availableSlots: List<CloudDevice>,
    onAssignSlot: (CloudDevice) -> Unit,
    onUnassignSlot: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PilgrimMenuSurface)
                    .border(BorderStroke(1.dp, if (assignedSlot != null) PilgrimBorderHover else PilgrimBorder), RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = assignedSlot?.name ?: stringResource(R.string.batch_select_slot),
                color = if (assignedSlot != null) PilgrimTextWhite else PilgrimTextSec,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("▾", color = PilgrimTextSec, fontSize = 12.sp)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = PilgrimMenuSurface,
        ) {
            if (assignedSlot != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.batch_clear_slot), color = PilgrimTextSec, fontSize = 13.sp) },
                    onClick = {
                        expanded = false
                        onUnassignSlot()
                    },
                )
            }
            availableSlots.forEach { slot ->
                DropdownMenuItem(
                    text = { Text(slot.name, color = PilgrimTextWhite, fontSize = 13.sp) },
                    onClick = {
                        expanded = false
                        onAssignSlot(slot)
                    },
                )
            }
        }
    }
}
