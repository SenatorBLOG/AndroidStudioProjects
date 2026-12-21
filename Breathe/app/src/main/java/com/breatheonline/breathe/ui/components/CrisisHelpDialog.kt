package com.breatheonline.breathe.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.theme.AppColors

internal data class Helpline(val region: String, val name: String, val phone: String?, val url: String)

/** Same services as on the website (CrisisHelp.tsx). Check that a number still works before changing it. */
internal val HELPLINES = listOf(
    Helpline("US / Canada", "988 Suicide & Crisis Lifeline", "988", "https://988lifeline.org"),
    Helpline("UK / Ireland", "Samaritans", "116 123", "https://www.samaritans.org"),
    Helpline("EU", "European Emergency Number", "112", "https://112.eu"),
    Helpline("Россия", "Телефон доверия для детей, подростков и родителей", "8 800 2000 122", "https://telefon-doveria.ru"),
    Helpline("España", "Teléfono de la Esperanza", "717 003 717", "https://telefonodelaesperanza.org"),
    Helpline("Worldwide", "Befrienders Worldwide", null, "https://www.befrienders.org"),
)

/** Replaces the AI answer when a message suggests the person may be in danger. */
@Composable
fun CrisisHelpDialog(colors: AppColors, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = colors.surface,
        title = { Text(stringResource(R.string.crisis_title), color = colors.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.crisis_subtitle), color = colors.title, style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.crisis_emergency), color = colors.title, style = MaterialTheme.typography.bodyMedium)
                HELPLINES.forEach { line ->
                    Column {
                        Text(line.region, color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
                        Text(line.name, color = colors.title, style = MaterialTheme.typography.titleSmall)
                        Row {
                            line.phone?.let { phone ->
                                // Opens the dialer with the number filled in; the user presses call
                                TextButton(onClick = { context.open(Intent.ACTION_DIAL, "tel:${phone.replace(" ", "")}") }) {
                                    Text(stringResource(R.string.crisis_call, phone), color = colors.primary)
                                }
                            }
                            TextButton(onClick = { context.open(Intent.ACTION_VIEW, line.url) }) {
                                Text(stringResource(R.string.crisis_website), color = colors.primary)
                            }
                        }
                    }
                }
                Text(stringResource(R.string.crisis_disclaimer), color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_close), color = colors.subtitle) }
        },
    )
}

private fun Context.open(action: String, uri: String) {
    try {
        startActivity(Intent(action, uri.toUri()))
    } catch (_: ActivityNotFoundException) {
        // A tablet without a dialer: the number stays visible on screen
    }
}
