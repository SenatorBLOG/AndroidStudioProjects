package com.breatheonline.breathe.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.breatheonline.breathe.R
import com.breatheonline.breathe.audio.AmbientPlayer
import com.breatheonline.breathe.audio.AmbientSound
import com.breatheonline.breathe.ui.theme.AppColors
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AmbientViewModel @Inject constructor(private val player: AmbientPlayer) : ViewModel() {
    val active = player.active
    fun toggle(sound: AmbientSound) = player.toggle(sound)
}

private val SOUNDS = listOf(
    Triple(AmbientSound.RAIN,   "🌧", R.string.ambient_rain),
    Triple(AmbientSound.OCEAN,  "🌊", R.string.ambient_ocean),
    Triple(AmbientSound.FOREST, "🍃", R.string.ambient_forest),
    Triple(AmbientSound.WHITE,  "💨", R.string.ambient_white),
)

/** Background sounds for a breathing session. Tap the active one to stop it. */
@Composable
fun AmbientSoundRow(
    colors: AppColors,
    modifier: Modifier = Modifier,
    viewModel: AmbientViewModel = hiltViewModel(),
) {
    val active by viewModel.active.collectAsState()
    Column(modifier) {
        Text(
            stringResource(R.string.ambient_title),
            style = MaterialTheme.typography.labelSmall,
            color = colors.subtitle,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            SOUNDS.forEach { (sound, emoji, labelRes) ->
                PillButton(
                    text     = "$emoji  ${stringResource(labelRes)}",
                    selected = active == sound,
                    colors   = colors,
                    onClick  = { viewModel.toggle(sound) },
                )
            }
        }
    }
}
