package com.pilgrimscan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimInputBg
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun SiteMasterDialog(
    initialProfile: SiteMasterProfile,
    onSave: (username: String, pass: String, isEnabled: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var username by remember { mutableStateOf(initialProfile.username) }
    var password by remember { mutableStateOf(initialProfile.password) }
    var isEnabled by remember { mutableStateOf(initialProfile.isEnabled) }
    var isPasswordVisible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.site_master_title), color = PilgrimTextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(stringResource(R.string.site_master_description), color = PilgrimTextSec, fontSize = 12.sp, lineHeight = 16.sp)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.username)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = authTextFieldColors(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password)) },
                    singleLine = true,
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                painter = painterResource(if (isPasswordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                contentDescription = null,
                                tint = if (isPasswordVisible) PilgrimStatusGreen else PilgrimTextSec,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = authTextFieldColors(),
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.site_master_enable), color = PilgrimTextWhite, fontSize = 13.sp)
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PilgrimVoidBg,
                            checkedTrackColor = PilgrimStatusGreen,
                            uncheckedThumbColor = PilgrimTextSec,
                            uncheckedTrackColor = PilgrimInputBg,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) {
                        Text(stringResource(R.string.cancel), color = PilgrimTextSec)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(username.trim(), password, isEnabled) },
                        colors = ButtonDefaults.buttonColors(containerColor = PilgrimStatusGreen),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(stringResource(R.string.save), fontWeight = FontWeight.Bold, color = PilgrimVoidBg)
                    }
                }
            }
        }
    }
}

@Composable
private fun authTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PilgrimTextWhite,
    unfocusedTextColor = PilgrimTextWhite,
    focusedBorderColor = PilgrimBorderHover,
    unfocusedBorderColor = PilgrimBorder,
    focusedContainerColor = PilgrimInputBg,
    unfocusedContainerColor = PilgrimInputBg,
)
