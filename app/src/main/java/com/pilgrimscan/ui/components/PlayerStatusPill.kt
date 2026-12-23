package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.media.rtsp.PlayerState
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimGlassBorder
import com.pilgrimscan.ui.theme.PilgrimHudPillBg
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun PlayerStatusPill(
    playerState: PlayerState,
    lastError: String?,
    onRetry: () -> Unit,
    onOpenAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (playerState != PlayerState.BUFFERING && playerState != PlayerState.ERROR) return

    Row(
        modifier =
            modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(PilgrimHudPillBg)
                .border(BorderStroke(1.dp, PilgrimGlassBorder), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (playerState == PlayerState.BUFFERING) {
            CircularProgressIndicator(
                color = CyberCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(R.string.player_connecting),
                color = PilgrimTextWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            val label =
                if (!lastError.isNullOrBlank()) {
                    lastError.substringBefore(":")
                } else {
                    stringResource(R.string.player_stream_unavailable)
                }
            Text(
                text = label,
                color = PilgrimTextWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            PillActionChip(
                text = stringResource(R.string.player_retry),
                onClick = onRetry,
            )
            PillActionChip(
                text = stringResource(R.string.credentials_title),
                onClick = onOpenAuth,
            )
        }
    }
}

@Composable
private fun PillActionChip(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x14FFFFFF))
                .border(BorderStroke(1.dp, Color(0x24FFFFFF)), RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = PilgrimTextWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
