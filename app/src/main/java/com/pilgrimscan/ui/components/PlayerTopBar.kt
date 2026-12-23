package com.pilgrimscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun PlayerTopBar(
    device: DiscoveredDevice,
    authStatus: CameraAuthStatus,
    showReticle: Boolean,
    isFillMode: Boolean,
    isMenuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onToggleReticle: () -> Unit,
    onToggleScale: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenProvision: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(authDotColor(authStatus)),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatDeviceHudTitle(device),
                color = PilgrimTextWhite,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerOptionsMenu(
                showReticle = showReticle,
                isFillMode = isFillMode,
                isMenuOpen = isMenuOpen,
                onMenuOpenChange = onMenuOpenChange,
                onToggleReticle = onToggleReticle,
                onToggleScale = onToggleScale,
                onOpenAuth = onOpenAuth,
                onOpenProvision = onOpenProvision,
            )
            HeaderModalSquare(
                iconRes = R.drawable.ic_close,
                contentDescription = stringResource(R.string.close),
                tint = PilgrimTextSec,
                onClick = onDismiss,
            )
        }
    }
}
