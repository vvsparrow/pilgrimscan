package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun PlayerVideoControls(
    isMuted: Boolean,
    isFillMode: Boolean,
    onToggleMute: () -> Unit,
    onToggleScale: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VideoOverlaySquare(
            iconRes = if (isMuted) R.drawable.ic_volume_off else R.drawable.ic_volume_on,
            contentDescription = stringResource(R.string.action_toggle_audio),
            tint = if (isMuted) PilgrimTextSec else PilgrimTextWhite,
            onClick = onToggleMute,
        )
        VideoOverlaySquare(
            iconRes = R.drawable.ic_aspect_fit,
            contentDescription = stringResource(if (isFillMode) R.string.player_mode_fit else R.string.player_mode_fill),
            tint = if (isFillMode) PilgrimTextWhite else PilgrimTextSec,
            onClick = onToggleScale,
        )
    }
}

@Composable
private fun VideoOverlaySquare(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xD918181B))
                .border(BorderStroke(1.dp, PilgrimBorderHover), RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
    }
}
