package com.breatheonline.breathe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.theme.AppColors

/** The website's guides. Each opens in the in-app reader. */
@Composable
fun GuidesScreen(navController: NavController, colors: AppColors) {
    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.btn_back), tint = colors.primary)
            }
            Text(stringResource(R.string.guides_title), style = MaterialTheme.typography.headlineSmall, color = colors.title)
        }
        LazyColumn(
            contentPadding      = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GUIDE_SECTIONS.forEach { section ->
                item(key = section.title) {
                    Text(
                        section.title,
                        style    = MaterialTheme.typography.titleMedium,
                        color    = colors.title,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
                items(section.guides, key = { it.path }) { guide ->
                    GuideRow(guide, colors) { navController.navigate(Route.article(GUIDES_HOST + guide.path)) }
                }
            }
        }
    }
}

@Composable
private fun GuideRow(guide: Guide, colors: AppColors, onClick: () -> Unit) {
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(guide.emoji, style = MaterialTheme.typography.titleLarge)
        Column(Modifier.weight(1f)) {
            Text(guide.title, style = MaterialTheme.typography.bodyMedium, color = colors.title, fontWeight = FontWeight.SemiBold)
            Text(guide.summary, style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
        }
    }
}
