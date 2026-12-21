package com.breatheonline.breathe.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.components.AtmosphericBackground
import com.breatheonline.breathe.ui.components.GlowButton
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.viewmodel.GuidanceMode
import com.breatheonline.breathe.viewmodel.OnboardingViewModel

private data class Choice<T>(val value: T, val emoji: String, val titleRes: Int, val hintRes: Int)

private val GOAL_CHOICES = listOf(
    Choice("sleep",  "😴", R.string.goal_better_sleep, R.string.onboarding_sleep_hint),
    Choice("stress", "😰", R.string.goal_less_stress,  R.string.onboarding_stress_hint),
    Choice("focus",  "🎯", R.string.goal_more_focus,   R.string.onboarding_focus_hint),
    Choice("energy", "⚡", R.string.goal_more_energy,  R.string.onboarding_energy_hint),
)

private val GUIDANCE_CHOICES = listOf(
    Choice(GuidanceMode.SILENT,    "👁",  R.string.onboarding_visual,    R.string.onboarding_visual_hint),
    Choice(GuidanceMode.VIBRATION, "📳", R.string.guidance_vibration,   R.string.onboarding_vibration_hint),
    Choice(GuidanceMode.VOICE,     "🎙", R.string.onboarding_voice,     R.string.onboarding_voice_hint),
)

/** Shown once, on the first launch. Everything here can be changed later in Profile. */
@Composable
fun OnboardingScreen(
    navController: NavController,
    colors: AppColors,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setReminder(granted)
    }

    fun toLogin() = navController.navigate(Route.LOGIN) { popUpTo(Route.ONBOARDING) { inclusive = true } }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        AtmosphericBackground(colors = colors)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.onboarding_welcome),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.title,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.onboarding_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.subtitle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            Section(R.string.onboarding_goal_title, colors) {
                GOAL_CHOICES.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { choice ->
                            ChoiceCard(choice, state.goal == choice.value, colors, Modifier.weight(1f)) {
                                viewModel.setGoal(choice.value)
                            }
                        }
                    }
                }
            }

            Section(R.string.onboarding_guidance_title, colors) {
                GUIDANCE_CHOICES.forEach { choice ->
                    ChoiceCard(choice, state.guidance == choice.value, colors, Modifier.fillMaxWidth()) {
                        viewModel.setGuidance(choice.value)
                    }
                }
            }

            Section(R.string.onboarding_reminder_title, colors) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.onboarding_reminder), style = MaterialTheme.typography.bodyMedium, color = colors.title)
                        Text(
                            stringResource(R.string.onboarding_reminder_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.subtitle,
                        )
                    }
                    Switch(
                        checked = state.reminder,
                        onCheckedChange = { wanted ->
                            val needsPermission = wanted &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            if (needsPermission) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else viewModel.setReminder(wanted)
                        },
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GlowButton(
                    text     = stringResource(R.string.onboarding_start),
                    colors   = colors,
                    modifier = Modifier.fillMaxWidth(),
                    onClick  = {
                        viewModel.finish {
                            // Login stays underneath, so Back from the first session leads to it
                            toLogin()
                            navController.navigate(Route.breathe(OnboardingViewModel.exerciseFor(state.goal)))
                        }
                    },
                )
                TextButton(onClick = { viewModel.finish { toLogin() } }) {
                    Text(stringResource(R.string.onboarding_skip), color = colors.subtitle, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun Section(titleRes: Int, colors: AppColors, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium, color = colors.title)
        content()
    }
}

@Composable
private fun <T> ChoiceCard(
    choice: Choice<T>,
    selected: Boolean,
    colors: AppColors,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.primary.copy(alpha = 0.16f) else colors.surface)
            .border(1.dp, if (selected) colors.primary else colors.subtitle.copy(alpha = 0.12f), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
    ) {
        Text(choice.emoji, style = MaterialTheme.typography.titleLarge)
        Column {
            Text(stringResource(choice.titleRes), style = MaterialTheme.typography.titleSmall, color = colors.title)
            Text(stringResource(choice.hintRes), style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
        }
    }
}
