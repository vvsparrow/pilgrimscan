package com.pilgrimscan.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorFilterModal(
    selectedVendor: CameraVendor?,
    onSelectVendor: (CameraVendor?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val options = listOf(
        null to stringResource(R.string.filter_all),
        CameraVendor.HIKVISION to "Hikvision / HiWatch / EZVIZ",
        CameraVendor.DAHUA to "Dahua / Imou",
        CameraVendor.UNIVIEW to "Uniview (UNV)",
        CameraVendor.ONVIF_GENERIC to "ONVIF Generic",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PilgrimSurface,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.vendor_filter_title),
                color = PilgrimTextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            options.forEach { (vendor, label) ->
                val isSelected = selectedVendor == vendor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectVendor(vendor)
                            onDismiss()
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) PilgrimStatusGreen else PilgrimTextWhite,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            onSelectVendor(vendor)
                            onDismiss()
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = PilgrimStatusGreen,
                            unselectedColor = PilgrimTextSec,
                        ),
                    )
                }
            }
        }
    }
}
