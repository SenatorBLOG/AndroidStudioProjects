package com.breatheonline.breathe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.ui.theme.AppColors

/** One option in a row of choices. */
@Composable
fun PillButton(text: String, selected: Boolean, colors: AppColors, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Text(
        text     = text,
        style    = MaterialTheme.typography.labelMedium,
        color    = if (selected) colors.primary else colors.subtitle,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.primary.copy(alpha = 0.16f) else colors.surface)
            .border(1.dp, if (selected) colors.primary else colors.subtitle.copy(alpha = 0.15f), shape)
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}
