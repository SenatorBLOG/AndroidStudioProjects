package com.breatheonline.breathe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.viewmodel.SupportStatus
import com.breatheonline.breathe.viewmodel.SupportViewModel

@Composable
fun SupportDialog(
    colors: AppColors,
    onDismiss: () -> Unit,
    viewModel: SupportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var message by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.prefill() }

    val sent = state.status == SupportStatus.SENT
    val canSend = state.status != SupportStatus.SENDING && SupportViewModel.canSend(state.email, message)
    val fieldStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.title)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = colors.surface,
        title = { Text(stringResource(R.string.support_title), color = colors.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            if (sent) {
                Text(stringResource(R.string.support_sent), color = colors.subtitle, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value           = state.email,
                        onValueChange   = viewModel::setEmail,
                        singleLine      = true,
                        textStyle       = fieldStyle,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        label           = { Text(stringResource(R.string.login_email), style = MaterialTheme.typography.bodySmall) },
                    )
                    OutlinedTextField(
                        value         = message,
                        onValueChange = { message = it.take(SupportViewModel.MAX_MESSAGE) },
                        textStyle     = fieldStyle,
                        modifier      = Modifier.heightIn(min = 120.dp, max = 240.dp),
                        label         = { Text(stringResource(R.string.support_message), style = MaterialTheme.typography.bodySmall) },
                    )
                    if (state.status == SupportStatus.FAILED) {
                        Text(
                            stringResource(R.string.support_failed),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (sent) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_done), color = colors.primary) }
            } else {
                TextButton(onClick = { viewModel.send(message) }, enabled = canSend) {
                    Text(stringResource(R.string.support_send), color = if (canSend) colors.primary else colors.subtitle)
                }
            }
        },
        dismissButton = {
            if (!sent) TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel), color = colors.subtitle) }
        },
    )
}
