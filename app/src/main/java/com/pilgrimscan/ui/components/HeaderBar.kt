package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimInputBg
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun HeaderBar(
    isSiteMasterActive: Boolean,
    onSiteMasterClick: () -> Unit,
    onExportClick: () -> Unit,
) {
    val keyBorderColor =
        if (isSiteMasterActive) {
            PilgrimStatusGreen.copy(alpha = 0.5f)
        } else {
            PilgrimBorder
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = stringResource(R.string.scan_title),
                color = PilgrimTextWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PilgrimInputBg)
                        .border(BorderStroke(1.dp, PilgrimBorder), RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onExportClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.export_title),
                    tint = PilgrimTextWhite,
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PilgrimInputBg)
                            .border(BorderStroke(1.dp, keyBorderColor), RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onSiteMasterClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_key),
                        contentDescription = stringResource(R.string.site_master_title),
                        tint = PilgrimTextWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (isSiteMasterActive) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 2.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(PilgrimStatusGreen),
                    )
                }
            }
        }
    }
}
