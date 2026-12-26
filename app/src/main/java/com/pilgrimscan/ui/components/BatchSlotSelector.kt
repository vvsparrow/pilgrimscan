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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimMenuSurface
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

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
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("▾", color = PilgrimTextSec, fontSize = 12.sp)
        }

        if (expanded) {
            val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
            Dialog(onDismissRequest = { expanded = false }) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
                    border = BorderStroke(1.dp, PilgrimBorder),
                    modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight),
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.batch_select_slot),
                                color = PilgrimTextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            HeaderModalSquare(
                                iconRes = R.drawable.ic_close,
                                contentDescription = stringResource(R.string.close),
                                tint = PilgrimTextSec,
                                onClick = { expanded = false },
                            )
                        }

                        if (assignedSlot != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PilgrimVoidBg)
                                        .border(BorderStroke(1.dp, PilgrimBorder), RoundedCornerShape(8.dp))
                                        .clickable(role = Role.Button) {
                                            expanded = false
                                            onUnassignSlot()
                                        }.padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Text(stringResource(R.string.batch_clear_slot), color = PilgrimTextSec, fontSize = 12.5.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (availableSlots.isEmpty()) {
                            Text(stringResource(R.string.batch_no_slots), color = PilgrimTextSec, fontSize = 12.5.sp)
                        } else {
                            availableSlots.chunked(2).forEachIndexed { rowIdx, pair ->
                                if (rowIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { slot ->
                                        Box(
                                            modifier =
                                                Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(PilgrimVoidBg)
                                                    .border(BorderStroke(1.dp, PilgrimBorder), RoundedCornerShape(9.dp))
                                                    .clickable(role = Role.Button) {
                                                        expanded = false
                                                        onAssignSlot(slot)
                                                    }.padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            Text(
                                                text = slot.name,
                                                color = PilgrimTextWhite,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
