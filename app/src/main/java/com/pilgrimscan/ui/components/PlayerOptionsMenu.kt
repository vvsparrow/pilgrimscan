package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimMenuSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun PlayerOptionsMenu(
    showReticle: Boolean,
    isFillMode: Boolean,
    isMenuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onToggleReticle: () -> Unit,
    onToggleScale: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenProvision: () -> Unit,
) {
    Box {
        HeaderModalSquare(
            iconRes = R.drawable.ic_more_vert,
            contentDescription = stringResource(R.string.action_camera_options),
            tint = PilgrimTextSec,
            onClick = { onMenuOpenChange(true) },
        )
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = { onMenuOpenChange(false) },
            containerColor = PilgrimMenuSurface,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.credentials_title), color = PilgrimTextWhite, fontSize = 13.5.sp) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_key), null, tint = PilgrimTextSec, modifier = Modifier.size(16.dp))
                },
                onClick = {
                    onMenuOpenChange(false)
                    onOpenAuth()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.provision_stream), color = PilgrimTextWhite, fontSize = 13.5.sp) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_share), null, tint = PilgrimTextSec, modifier = Modifier.size(16.dp))
                },
                onClick = {
                    onMenuOpenChange(false)
                    onOpenProvision()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(R.string.action_toggle_reticle),
                        color = if (showReticle) PilgrimTextWhite else PilgrimTextSec,
                        fontSize = 13.5.sp,
                    )
                },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_reticle_grid),
                        null,
                        tint = if (showReticle) PilgrimTextWhite else PilgrimTextSec,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = {
                    onMenuOpenChange(false)
                    onToggleReticle()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(if (isFillMode) R.string.player_mode_fit else R.string.player_mode_fill),
                        color = PilgrimTextSec,
                        fontSize = 13.5.sp,
                    )
                },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_aspect_fit), null, tint = PilgrimTextSec, modifier = Modifier.size(16.dp))
                },
                onClick = {
                    onMenuOpenChange(false)
                    onToggleScale()
                },
            )
        }
    }
}

@Composable
fun HeaderModalSquare(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0x14FFFFFF))
                .border(BorderStroke(1.dp, Color(0x14FFFFFF)), RoundedCornerShape(6.dp))
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
    }
}
