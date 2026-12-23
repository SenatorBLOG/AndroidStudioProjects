package com.breatheonline.breathe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.models.LeaderboardEntryDto
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.unescapeHtml
import com.breatheonline.breathe.viewmodel.LeaderboardTab
import com.breatheonline.breathe.viewmodel.LeaderboardViewModel
import kotlin.math.roundToInt

@Composable
fun LeaderboardScreen(
    navController: NavController,
    colors: AppColors,
    viewModel: LeaderboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.btn_back), tint = colors.primary)
            }
            Text(stringResource(R.string.leaderboard_title), style = MaterialTheme.typography.headlineSmall, color = colors.title)
        }

        TabRow(
            selectedTabIndex = state.tab.ordinal,
            containerColor   = colors.background,
            contentColor     = colors.primary,
            divider          = {},
        ) {
            LeaderboardTab.entries.forEach { tab ->
                Tab(
                    selected = state.tab == tab,
                    onClick  = { viewModel.select(tab) },
                    text     = {
                        Text(
                            stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.tab == tab) colors.primary else colors.subtitle,
                        )
                    },
                )
            }
        }

        val entries = state.entries
        when {
            state.failed -> Message(R.string.leaderboard_error, colors) {
                TextButton(onClick = viewModel::load) { Text(stringResource(R.string.btn_retry), color = colors.primary) }
            }
            entries == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
            entries.isEmpty() -> Message(R.string.leaderboard_empty, colors)
            else -> LazyColumn(
                contentPadding      = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries, key = { it.rank }) { entry ->
                    EntryRow(entry, state.tab, isMe = entry.userId != null && entry.userId == state.myUserId, colors = colors)
                }
            }
        }
    }
}

@Composable
private fun Message(textRes: Int, colors: AppColors, action: @Composable () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxSize().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(textRes), style = MaterialTheme.typography.bodyMedium, color = colors.subtitle)
        action()
    }
}

@Composable
private fun EntryRow(entry: LeaderboardEntryDto, tab: LeaderboardTab, isMe: Boolean, colors: AppColors) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isMe) colors.primary.copy(alpha = 0.14f) else colors.surface, shape)
            .border(1.dp, if (isMe) colors.primary else colors.surface, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text     = when (entry.rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "${entry.rank}" },
            style    = MaterialTheme.typography.titleMedium,
            color    = colors.subtitle,
            modifier = Modifier.width(40.dp),
        )
        Column(Modifier.weight(1f)) {
            // The server names users without a nickname "Anonymous"
            val name = entry.displayName?.unescapeHtml()?.takeUnless { it.isBlank() || it == "Anonymous" }
                ?: stringResource(R.string.globe_author_fallback)
            Text(
                text       = if (isMe) stringResource(R.string.leaderboard_you, name) else name,
                style      = MaterialTheme.typography.bodyMedium,
                color      = colors.title,
                fontWeight = FontWeight.SemiBold,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis,
            )
            if (tab != LeaderboardTab.STREAK && entry.sessions != null) {
                Text(
                    stringResource(R.string.leaderboard_sessions, entry.sessions),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.subtitle,
                )
            }
        }
        Text(
            text = if (tab == LeaderboardTab.STREAK) stringResource(R.string.leaderboard_days, entry.streak ?: 0)
                   else "${(entry.totalMins ?: 0.0).roundToInt()} ${stringResource(R.string.stat_unit_min)}",
            style = MaterialTheme.typography.titleSmall,
            color = colors.primary,
        )
    }
}
