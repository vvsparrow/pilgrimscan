package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextMuted
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun ExportReportDialog(
    totalDevices: Int,
    onExportPdf: (siteName: String) -> Unit,
    onExportCsv: (siteName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var siteNameInput by remember { mutableStateOf("") }
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.92f).dp

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
            modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight).padding(horizontal = 8.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(
                    text = stringResource(R.string.export_dialog_tag),
                    color = PilgrimTextSec,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.export_dialog_title),
                    color = PilgrimTextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(R.string.export_dialog_subtitle, totalDevices),
                    color = PilgrimTextSec,
                    fontSize = 12.5.sp,
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = siteNameInput,
                    onValueChange = { siteNameInput = it },
                    label = { Text(stringResource(R.string.export_site_name_label), fontSize = 11.5.sp, color = PilgrimTextSec) },
                    placeholder = {
                        Text(
                            stringResource(R.string.export_site_name_placeholder),
                            color = PilgrimTextMuted,
                            fontSize = 12.sp,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PilgrimTextWhite,
                        unfocusedTextColor = PilgrimTextWhite,
                        focusedBorderColor = PilgrimBorderHover,
                        unfocusedBorderColor = PilgrimBorder,
                        focusedContainerColor = PilgrimVoidBg,
                        unfocusedContainerColor = PilgrimVoidBg,
                        cursorColor = PilgrimTextWhite,
                    ),
                )

                Spacer(modifier = Modifier.height(14.dp))

                ExportFormatTile(
                    title = stringResource(R.string.export_pdf_title),
                    description = stringResource(R.string.export_pdf_desc),
                    badgeText = "PDF",
                    accentColor = PilgrimTextWhite,
                    iconRes = R.drawable.ic_share,
                    onClick = { onExportPdf(siteNameInput.trim()) },
                )

                Spacer(modifier = Modifier.height(10.dp))

                ExportFormatTile(
                    title = stringResource(R.string.export_csv_title),
                    description = stringResource(R.string.export_csv_desc),
                    badgeText = "CSV",
                    accentColor = PilgrimTextSec,
                    iconRes = R.drawable.ic_share,
                    onClick = { onExportCsv(siteNameInput.trim()) },
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.cancel),
                            color = PilgrimTextSec,
                            fontSize = 13.5.sp,
                        )
                    }
                }
            }
        }
    }
}
