package com.pilgrimscan.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.qr.QrParsedPayload
import com.pilgrimscan.feat.cloud.qr.QrPayloadParser
import com.pilgrimscan.feat.cloud.qr.QrScanOutcome
import com.pilgrimscan.feat.cloud.qr.QrScannerClient
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg
import kotlinx.coroutines.launch

@Composable
fun ProvisionQrActionsRow(
    qrScannerClient: QrScannerClient,
    onPayloadParsed: (QrParsedPayload) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    fun dispatchRaw(raw: String) {
        val parsed = QrPayloadParser.parse(raw)
        if (parsed is QrParsedPayload.Invalid) {
            Toast.makeText(context, context.getString(R.string.qr_invalid), Toast.LENGTH_SHORT).show()
        } else {
            onPayloadParsed(parsed)
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompactInputChip(
            iconRes = R.drawable.ic_qr_code,
            label = stringResource(R.string.scan_qr),
            modifier = Modifier.weight(1f),
            onClick = {
                scope.launch {
                    when (val outcome = qrScannerClient.scanQr()) {
                        is QrScanOutcome.Success -> dispatchRaw(outcome.rawValue)
                        is QrScanOutcome.Unavailable ->
                            Toast.makeText(context, context.getString(R.string.qr_unavailable), Toast.LENGTH_LONG).show()
                        is QrScanOutcome.Failed ->
                            Toast.makeText(context, outcome.reason, Toast.LENGTH_SHORT).show()
                        is QrScanOutcome.Cancelled -> Unit
                    }
                }
            },
        )
        CompactInputChip(
            iconRes = R.drawable.ic_paste,
            label = stringResource(R.string.paste_clipboard),
            modifier = Modifier.weight(1f),
            onClick = { dispatchRaw(clipboard.getText()?.text.orEmpty()) },
        )
    }
}

@Composable
private fun CompactInputChip(
    iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            modifier
                .height(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PilgrimVoidBg)
                .border(BorderStroke(1.dp, PilgrimBorder), RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = PilgrimTextWhite,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = PilgrimTextWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
