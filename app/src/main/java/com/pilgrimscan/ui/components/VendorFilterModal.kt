package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun VendorFilterModal(
    selectedVendor: CameraVendor?,
    onSelectVendor: (CameraVendor?) -> Unit,
    onDismiss: () -> Unit,
) {
    val options =
        listOf(
            null to stringResource(R.string.filter_all),
            CameraVendor.HIKVISION to "Hikvision / HiWatch",
            CameraVendor.DAHUA to "Dahua / Imou",
            CameraVendor.UNIVIEW to "Uniview (UNV)",
            CameraVendor.TP_LINK to "TP-Link / Tapo",
            CameraVendor.ONVIF_GENERIC to "ONVIF Generic",
        )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.vendor_filter_title),
                        color = PilgrimTextWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    HeaderModalSquare(
                        iconRes = R.drawable.ic_close,
                        contentDescription = stringResource(R.string.close),
                        tint = PilgrimTextSec,
                        onClick = onDismiss,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                options.chunked(2).forEachIndexed { rowIndex, rowItems ->
                    if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { (vendor, label) ->
                            val isSelected = selectedVendor == vendor
                            Column(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) PilgrimBorder else PilgrimVoidBg)
                                        .border(
                                            BorderStroke(1.dp, if (isSelected) PilgrimBorderHover else PilgrimBorder),
                                            RoundedCornerShape(10.dp),
                                        ).clickable(role = Role.Button) {
                                            onSelectVendor(vendor)
                                            onDismiss()
                                        }.padding(horizontal = 10.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) PilgrimTextWhite else PilgrimTextSec,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
