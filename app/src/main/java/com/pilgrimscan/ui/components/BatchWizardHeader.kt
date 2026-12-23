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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.qr.QrParsedPayload
import com.pilgrimscan.feat.cloud.qr.QrScannerClient
import com.pilgrimscan.feat.ui.model.BatchOnboardingTab
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun BatchWizardHeader(
    isCloudAuthenticated: Boolean,
    claimToken: String?,
    selectedTab: BatchOnboardingTab,
    qrScannerClient: QrScannerClient,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onClaimTokenChange: (String?) -> Unit,
    onSelectTab: (BatchOnboardingTab) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.batch_wizard_title),
                color = PilgrimTextWhite,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isCloudAuthenticated) {
                Text(
                    text = stringResource(R.string.cloud_sign_out),
                    color = PilgrimTextSec,
                    fontSize = 12.sp,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button, onClick = onLogout)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.cloud_sign_in),
                    color = PilgrimTextWhite,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(PilgrimBorder)
                            .clickable(role = Role.Button, onClick = onOpenAuth)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        if (isCloudAuthenticated) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.cloud_signed_in),
                color = PilgrimDotLive,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = claimToken.orEmpty(),
            onValueChange = { onClaimTokenChange(it) },
            label = { Text(stringResource(R.string.claim_token_label), color = PilgrimTextSec, fontSize = 12.sp) },
            singleLine = true,
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PilgrimTextWhite,
                unfocusedTextColor = PilgrimTextWhite,
                focusedBorderColor = PilgrimBorderHover,
                unfocusedBorderColor = PilgrimBorder,
                focusedContainerColor = PilgrimVoidBg,
                unfocusedContainerColor = PilgrimVoidBg,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))
        ProvisionQrActionsRow(
            qrScannerClient = qrScannerClient,
            onPayloadParsed = { parsed ->
                if (parsed is QrParsedPayload.ClaimToken) {
                    onClaimTokenChange(parsed.token)
                }
            },
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WizardTabChip(
                label = stringResource(R.string.batch_tab_auto),
                selected = selectedTab == BatchOnboardingTab.AUTO_SYNC,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(BatchOnboardingTab.AUTO_SYNC) },
            )
            WizardTabChip(
                label = stringResource(R.string.batch_tab_slots),
                selected = selectedTab == BatchOnboardingTab.VISUAL_MAP,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(BatchOnboardingTab.VISUAL_MAP) },
            )
        }
    }
}

@Composable
private fun WizardTabChip(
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
                .padding(vertical = 8.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) PilgrimTextWhite else PilgrimTextSec,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
