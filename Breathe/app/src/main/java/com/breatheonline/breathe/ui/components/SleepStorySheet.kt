package com.breatheonline.breathe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.simpleMarkdown
import com.breatheonline.breathe.viewmodel.STORY_SPEEDS
import com.breatheonline.breathe.viewmodel.SleepStoryViewModel
import com.breatheonline.breathe.viewmodel.StoryLength
import com.breatheonline.breathe.viewmodel.StoryState
import com.breatheonline.breathe.viewmodel.StoryTheme

/** An AI bedtime story: pick a scene and a length, then read it or listen to it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepStorySheet(viewModel: SleepStoryViewModel, colors: AppColors, onDismiss: () -> Unit, onGetPremium: () -> Unit = {}) {
    val state    by viewModel.storyState.collectAsState()
    val options  by viewModel.options.collectAsState()
    val speaking by viewModel.speaking.collectAsState()

    // The narration stops if the phone goes to sleep, so keep the screen on while it plays
    val view = LocalView.current
    DisposableEffect(speaking) {
        view.keepScreenOn = speaking
        onDispose { view.keepScreenOn = false }
    }

    ModalBottomSheet(
        onDismissRequest = { viewModel.reset(); onDismiss() },
        sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor   = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.story_title), style = MaterialTheme.typography.titleLarge, color = colors.title)

            when (val s = state) {
                is StoryState.Loading -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                ) {
                    CircularProgressIndicator(color = colors.primary)
                    Text(stringResource(R.string.home_crafting_story), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
                }

                is StoryState.Success -> {
                    GlowButton(
                        text     = stringResource(if (speaking) R.string.story_stop else R.string.story_listen),
                        colors   = colors,
                        onClick  = viewModel::toggleNarration,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OptionRow(R.string.story_speed, colors) {
                        STORY_SPEEDS.forEach { speed ->
                            PillButton("$speed×", options.speed == speed, colors, onClick = { viewModel.setSpeed(speed) })
                        }
                    }
                    Text(
                        simpleMarkdown(s.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.background, RoundedCornerShape(16.dp))
                            .padding(18.dp),
                    )
                    PillButton(stringResource(R.string.home_generate_another), false, colors, onClick = viewModel::reset)
                }

                is StoryState.PremiumRequired -> {
                    Text(
                        com.breatheonline.breathe.utils.tr("Sleep stories are part of Premium."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.title,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    androidx.compose.material3.Button(
                        onClick  = onGetPremium,
                        colors   = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(com.breatheonline.breathe.utils.tr("Get Premium")) }
                }
                is StoryState.Idle, is StoryState.Error -> {
                    OptionRow(R.string.story_scene, colors) {
                        StoryTheme.entries.forEach { theme ->
                            PillButton(
                                "${theme.emoji}  ${stringResource(theme.labelRes)}",
                                options.theme == theme, colors, onClick = { viewModel.setTheme(theme) },
                            )
                        }
                    }
                    OptionRow(R.string.story_length, colors) {
                        StoryLength.entries.forEach { length ->
                            PillButton(stringResource(length.labelRes), options.length == length, colors, onClick = { viewModel.setLength(length) })
                        }
                    }
                    if (s is StoryState.Error) {
                        Text(
                            stringResource(s.messageRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    GlowButton(
                        text     = stringResource(R.string.home_generate_story_button),
                        colors   = colors,
                        onClick  = viewModel::generateStory,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionRow(titleRes: Int, colors: AppColors, pills: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            pills()
        }
    }
}
