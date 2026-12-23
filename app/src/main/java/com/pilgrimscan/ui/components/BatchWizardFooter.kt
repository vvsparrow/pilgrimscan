package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.batch.BatchSummary
import com.pilgrimscan.feat.ui.model.BatchOnboardingTab
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun BatchWizardFooter(
    summary: BatchSummary,
    tab: BatchOnboardingTab,
    autoCount: Int,
    mappedCount: Int,
    isRunning: Boolean,
    hasAuthOrClaim: Boolean,
    onStartAutoSync: () -> Unit,
    onStartMapped: () -> Unit,
    onRetryFailed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val compactPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)

    if (summary.totalCount > 0) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.batch_progress_summary, summary.onlineCount, summary.totalCount),
            color = PilgrimDotLive,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onDismiss,
            contentPadding = compactPadding,
            modifier = Modifier.weight(1f).height(42.dp),
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, PilgrimBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PilgrimTextSec),
        ) {
            Text(stringResource(R.string.close), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (summary.failedCount > 0 && !isRunning) {
            OutlinedButton(
                onClick = onRetryFailed,
                contentPadding = compactPadding,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, PilgrimBorderHover),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PilgrimTextWhite),
            ) {
                Text(
                    stringResource(R.string.batch_retry_failed, summary.failedCount),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            val actionCount = if (tab == BatchOnboardingTab.AUTO_SYNC) autoCount else mappedCount
            val labelRes = if (tab == BatchOnboardingTab.AUTO_SYNC) R.string.batch_connect_all else R.string.batch_push_mapped
            Button(
                onClick = { if (tab == BatchOnboardingTab.AUTO_SYNC) onStartAutoSync() else onStartMapped() },
                enabled = !isRunning && actionCount > 0 && hasAuthOrClaim,
                contentPadding = compactPadding,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, PilgrimBorderHover),
                colors = ButtonDefaults.buttonColors(containerColor = PilgrimBorder, contentColor = PilgrimTextWhite),
            ) {
                Text(
                    stringResource(labelRes, actionCount),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
