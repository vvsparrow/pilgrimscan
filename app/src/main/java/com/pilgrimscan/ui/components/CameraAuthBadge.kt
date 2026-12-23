package com.pilgrimscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimStatusWarning
import com.pilgrimscan.ui.theme.PilgrimTextSec

@Composable
fun CameraAuthBadge(
    authStatus: CameraAuthStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (statusText, statusColor) =
        when (authStatus) {
            CameraAuthStatus.AUTHORIZED ->
                stringResource(R.string.auth_status_authorized) to PilgrimStatusGreen
            CameraAuthStatus.SAVED_UNVERIFIED ->
                stringResource(R.string.auth_status_saved_unverified) to PilgrimTextSec
            CameraAuthStatus.FACTORY_DEFAULT ->
                stringResource(R.string.auth_status_factory_default) to PilgrimStatusWarning
            CameraAuthStatus.UNAUTHORIZED ->
                stringResource(R.string.auth_status_unauthorized) to PilgrimStatusAlert
            CameraAuthStatus.CHECKING ->
                stringResource(R.string.auth_status_checking) to CyberCyan
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .padding(8.dp)
                .background(statusColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                .border(1.dp, statusColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        androidx.compose.foundation.layout.Box(
            modifier =
                Modifier
                    .size(6.dp)
                    .background(statusColor, CircleShape),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = statusText,
            color = statusColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
