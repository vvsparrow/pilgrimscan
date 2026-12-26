package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pilgrimscan.R
import com.pilgrimscan.feat.ui.model.CloudAuthUiStep
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun CloudAuthDialog(
    step: CloudAuthUiStep,
    initialEmail: String = "",
    mfaChannel: String?,
    errorMessage: String?,
    isLoading: Boolean,
    onLoginSubmit: (email: String, password: String) -> Unit,
    onMfaSubmit: (code: String) -> Unit,
    onPollMfa: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (step == CloudAuthUiStep.IDLE) return

    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var mfaCode by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(
                    text = stringResource(if (step == CloudAuthUiStep.MFA) R.string.cloud_mfa_title else R.string.batch_cloud_title),
                    color = PilgrimTextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (step == CloudAuthUiStep.MFA) {
                    CloudMfaFields(
                        mfaChannel = mfaChannel,
                        mfaCode = mfaCode,
                        isLoading = isLoading,
                        onMfaCodeChange = { mfaCode = it },
                        onPollMfa = onPollMfa,
                    )
                } else {
                    CloudLoginFields(
                        email = email,
                        password = password,
                        isPasswordVisible = isPasswordVisible,
                        onEmailChange = { email = it },
                        onPasswordChange = { password = it },
                        onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage, color = PilgrimStatusAlert, fontSize = 12.sp)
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
                        onClick = {
                            if (step == CloudAuthUiStep.MFA) {
                                onMfaSubmit(mfaCode.trim())
                            } else {
                                onLoginSubmit(email.trim(), password)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, PilgrimBorderHover),
                        colors = ButtonDefaults.buttonColors(containerColor = PilgrimBorder, contentColor = PilgrimTextWhite),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = PilgrimTextWhite, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Text(
                                stringResource(if (step == CloudAuthUiStep.MFA) R.string.cloud_verify else R.string.cloud_sign_in),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
