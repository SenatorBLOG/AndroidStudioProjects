package com.breatheonline.breathe.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.breatheonline.breathe.ui.icons.LucideAppIcons
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.viewmodel.PremiumViewModel

/** Shown until Google Play tells us the local price. */
private const val FALLBACK_PRICE = "$5.99"

@Composable
fun PremiumScreen(colors: AppColors, navController: NavController, viewModel: PremiumViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val activity = LocalContext.current.findActivity()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
                .border(1.dp, colors.subtitle.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                .clickable(onClickLabel = tr("Back")) { navController.popBackStack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"), tint = colors.subtitle, modifier = Modifier.size(18.dp))
        }

        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.primary.copy(alpha = 0.16f))
                .align(Alignment.CenterHorizontally),
            contentAlignment = Alignment.Center,
        ) {
            Icon(LucideAppIcons.Sparkles, contentDescription = null, tint = colors.primary, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            tr("Premium forever"),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.title,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            tr("The price of one cup of coffee. Once, forever, no subscriptions."),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.subtitle,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(28.dp))
        Benefit(LucideAppIcons.Sparkles, "Unlimited AI coach", "Talk as much as you need. Free accounts get 5 messages a day.", colors)
        Benefit(LucideAppIcons.MoonStar, "Sleep stories", "A new calm story every night, read aloud.", colors)
        Benefit(LucideAppIcons.BookOpen, "AI insights from your diary", "Themes and mood in your notes, explained.", colors)

        Spacer(Modifier.height(24.dp))
        if (state.premium) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.primary.copy(alpha = 0.14f))
                    .padding(16.dp),
            ) {
                Icon(LucideAppIcons.CircleCheck, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("Premium is active. Thank you!"), color = colors.title, style = MaterialTheme.typography.titleSmall)
            }
        } else {
            Button(
                onClick  = { activity?.let(viewModel::buy) },
                enabled  = !state.busy && activity != null,
                shape    = RoundedCornerShape(16.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                if (state.busy) CircularProgressIndicator(color = colors.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Text(tr("Buy for %1\$s", state.price ?: FALLBACK_PRICE), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = viewModel::restore, enabled = !state.busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(tr("Restore purchase"), color = colors.primary)
            }
        }

        state.message?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = colors.title, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(16.dp))
        Text(
            tr("Payment through Google Play. One time, no subscription, nothing charged later."),
            style = MaterialTheme.typography.labelSmall,
            color = colors.subtitle,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Benefit(icon: ImageVector, title: String, text: String, colors: AppColors) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .padding(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(tr(title), style = MaterialTheme.typography.titleSmall, color = colors.title, fontWeight = FontWeight.SemiBold)
            Text(tr(text), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity       -> this
    is ContextWrapper -> baseContext.findActivity()
    else              -> null
}
