package com.breatheonline.breathe.ui.screens.profile

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.theme.AppColors
import java.io.File

private val DANGER = Color(0xFFFF7070)

/** Privacy policy, data export and account deletion. Google Play requires the last one in the app. */
@Composable
internal fun AccountSection(
    colors: AppColors,
    busy: Boolean,
    failed: Boolean,
    onPrivacyPolicy: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.padding(horizontal = 20.dp)) {
        SectionCard(stringResource(R.string.account_section_title), colors) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AccountRow(R.string.privacy_title, colors.title, !busy, onPrivacyPolicy)
                AccountRow(R.string.account_export, colors.title, !busy, onExport)
                AccountRow(R.string.account_delete, DANGER, !busy) { confirmDelete = true }
                if (busy) LinearProgressIndicator(color = colors.primary, modifier = Modifier.fillMaxWidth())
                if (failed) {
                    Text(
                        stringResource(R.string.account_action_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = DANGER,
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        DeleteAccountDialog(
            colors    = colors,
            onConfirm = { confirmDelete = false; onDelete() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun AccountRow(labelRes: Int, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text     = stringResource(labelRes),
        style    = MaterialTheme.typography.bodyMedium,
        color    = color,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

/** Typing a word makes it impossible to delete an account with two accidental taps. */
@Composable
private fun DeleteAccountDialog(colors: AppColors, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val word = stringResource(R.string.account_delete_word)
    var typed by rememberSaveable { mutableStateOf("") }
    val confirmed = typed.trim().equals(word, ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = colors.surface,
        title = { Text(stringResource(R.string.account_delete_title), color = colors.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.account_delete_body), color = colors.subtitle, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value         = typed,
                    onValueChange = { typed = it },
                    singleLine    = true,
                    textStyle     = MaterialTheme.typography.bodyMedium.copy(color = colors.title),
                    label         = { Text(stringResource(R.string.account_delete_type, word), style = MaterialTheme.typography.bodySmall) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmed) {
                Text(stringResource(R.string.account_delete_confirm), color = if (confirmed) DANGER else colors.subtitle)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel), color = colors.primary) }
        },
    )
}

internal fun shareExport(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, null))
}
