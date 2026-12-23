package com.breatheonline.breathe.ui.screens

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.components.AuthTextField
import com.breatheonline.breathe.ui.components.PasswordTextField
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.viewmodel.AuthViewModel
import com.breatheonline.breathe.viewmodel.AuthViewModel.ResetStep
import kotlinx.coroutines.delay

/**
 * Forgot password: the user types the account email, gets a 6-digit code by email,
 * types it here, chooses a new password and is signed in. No support mail involved.
 */
@Composable
internal fun PasswordResetDialog(
    state: AuthViewModel.ResetUi,
    initialEmail: String,
    colors: AppColors,
    onSendCode: (String) -> Unit,
    onCheckCode: (String) -> Unit,
    onSetPassword: (String) -> Unit,
    onChangeEmail: () -> Unit,
    onClose: () -> Unit,
) {
    var email    by remember { mutableStateOf(state.email.ifBlank { initialEmail.trim() }) }
    var code     by remember(state.step) { mutableStateOf("") }
    var password by remember(state.step) { mutableStateOf("") }

    // Seconds until "send again" is allowed
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.resendAt) {
        while (System.currentTimeMillis() < state.resendAt) { now = System.currentTimeMillis(); delay(500) }
        now = System.currentTimeMillis()
    }
    val resendIn = ((state.resendAt - now + 999) / 1000).coerceAtLeast(0)

    val emailOk = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val codeOk = code.length == 6
    val passwordOk = password.length >= 8

    AlertDialog(
        onDismissRequest = { if (!state.busy) onClose() },
        containerColor   = colors.surface,
        title = { Text(stringResource(R.string.forgot_password), color = colors.title, style = MaterialTheme.typography.titleLarge) },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (state.step) {
                    ResetStep.EMAIL -> {
                        Hint(tr("Enter the email of your account. We'll send a 6-digit code to it."), colors)
                        AuthTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = stringResource(R.string.login_email),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { if (emailOk) onSendCode(email) }),
                            colors = colors,
                        )
                        Hint(tr("Signed up with Google? Just tap \"Sign in with Google\": no password needed."), colors, small = true)
                    }
                    ResetStep.CODE -> {
                        Hint(tr("We sent a code to %1\$s. Check your inbox and spam folder.", state.email), colors)
                        AuthTextField(
                            value = code,
                            onValueChange = { v -> code = v.filter(Char::isDigit).take(6) },
                            label = tr("Code from the email"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { if (codeOk) onCheckCode(code) }),
                            colors = colors,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onChangeEmail, enabled = !state.busy) {
                                Text(tr("Change email"), color = colors.subtitle)
                            }
                            TextButton(onClick = { onSendCode(state.email) }, enabled = !state.busy && resendIn == 0L) {
                                Text(
                                    if (resendIn > 0) tr("Send again in %1\$d s", resendIn.toInt()) else tr("Send again"),
                                    color = if (resendIn > 0) colors.subtitle else colors.primary,
                                )
                            }
                        }
                    }
                    ResetStep.PASSWORD -> {
                        Hint(tr("Code accepted. Choose a new password: at least 8 characters."), colors)
                        PasswordTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = tr("New password"),
                            imeAction = ImeAction.Done,
                            keyboardActions = KeyboardActions(onDone = { if (passwordOk) onSetPassword(password) }),
                            colors = colors,
                        )
                    }
                }
                state.error?.let { Text(it, color = Color(0xFFE57373), style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            val (label, enabled, action) = when (state.step) {
                ResetStep.EMAIL    -> Triple(tr("Send code"), emailOk, { onSendCode(email) })
                ResetStep.CODE     -> Triple(tr("Next"), codeOk, { onCheckCode(code) })
                ResetStep.PASSWORD -> Triple(tr("Save and sign in"), passwordOk, { onSetPassword(password) })
            }
            TextButton(onClick = action, enabled = enabled && !state.busy) {
                if (state.busy) CircularProgressIndicator(Modifier.size(16.dp), color = colors.primary, strokeWidth = 2.dp)
                else Text(label, color = if (enabled) colors.primary else colors.subtitle, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !state.busy) {
                Text(stringResource(R.string.profile_cancel), color = colors.subtitle)
            }
        },
    )
}

@Composable
private fun Hint(text: String, colors: AppColors, small: Boolean = false) {
    Text(
        text,
        color = if (small) colors.subtitle.copy(alpha = 0.75f) else colors.subtitle,
        style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
    )
}
