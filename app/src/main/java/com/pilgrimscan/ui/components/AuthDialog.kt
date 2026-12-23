package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun AuthDialog(
    host: String,
    initialUser: String,
    initialPass: String,
    onSave: (username: String, pass: String, applyToAll: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var username by remember(initialUser) { mutableStateOf(initialUser) }
    var password by remember(initialPass) { mutableStateOf(initialPass) }
    var applyToAll by remember { mutableStateOf(false) }
    var isPasswordVisible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.credentials_title), color = PilgrimTextWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(host, color = PilgrimTextSec, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.username), color = PilgrimTextSec) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = dialogTextFieldColors(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password), color = PilgrimTextSec) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                painter = painterResource(if (isPasswordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                contentDescription = null,
                                tint = if (isPasswordVisible) PilgrimTextWhite else PilgrimTextSec,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = dialogTextFieldColors(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { applyToAll = !applyToAll },
                ) {
                    Checkbox(
                        checked = applyToAll,
                        onCheckedChange = { applyToAll = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = PilgrimBorderHover,
                            uncheckedColor = PilgrimTextSec,
                            checkmarkColor = PilgrimTextWhite,
                        ),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.apply_to_all_cameras), color = PilgrimTextSec, fontSize = 12.5.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, PilgrimBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PilgrimTextSec),
                    ) {
                        Text(stringResource(R.string.cancel), fontSize = 13.5.sp)
                    }
                    Button(
                        onClick = { onSave(username.trim(), password, applyToAll) },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, PilgrimBorderHover),
                        colors = ButtonDefaults.buttonColors(containerColor = PilgrimBorder, contentColor = PilgrimTextWhite),
                    ) {
                        Text(stringResource(R.string.save), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun dialogTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PilgrimTextWhite,
    unfocusedTextColor = PilgrimTextWhite,
    focusedBorderColor = PilgrimBorderHover,
    unfocusedBorderColor = PilgrimBorder,
    focusedContainerColor = PilgrimVoidBg,
    unfocusedContainerColor = PilgrimVoidBg,
    cursorColor = PilgrimTextWhite,
)
