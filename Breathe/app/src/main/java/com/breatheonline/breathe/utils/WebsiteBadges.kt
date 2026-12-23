package com.breatheonline.breathe.utils

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.EarnedBadge
import com.breatheonline.breathe.data.models.WebsiteBadge

/**
 * The badges the website awards, in the website's order (api/services/achievementService.js).
 * The live server stores which ones a user earned but has no GET /achievements yet,
 * so the app keeps the list itself and reads the earned ones from GET /auth/me.
 */
internal val WEBSITE_BADGES: List<Pair<String, Pair<String, String>>> = listOf(
    "first_breath" to ("First Breath" to "Complete your first session"),
    "sessions_5"   to ("Getting Started" to "5 sessions completed"),
    "sessions_10"  to ("Dedicated" to "10 sessions completed"),
    "sessions_50"  to ("Committed" to "50 sessions completed"),
    "sessions_100" to ("Century" to "100 sessions completed"),
    "streak_3"     to ("Warming Up" to "3-day streak"),
    "streak_7"     to ("Week Warrior" to "7-day streak"),
    "streak_30"    to ("Monthly Master" to "30-day streak"),
    "long_session" to ("Deep Diver" to "A session lasting 20+ minutes"),
    "early_bird"   to ("Early Bird" to "Session before 7 AM"),
    "night_owl"    to ("Night Owl" to "Session after 11 PM"),
    "mood_boost"   to ("Mood Boost" to "Mood improved by 3+ points after a session"),
)

/** Every website badge, marked earned where [earned] has it. */
internal fun websiteBadgesFrom(earned: List<EarnedBadge>?): List<WebsiteBadge> {
    val unlockedAt = earned.orEmpty().associate { it.id to it.unlockedAt }
    return WEBSITE_BADGES.map { (id, text) ->
        WebsiteBadge(
            id = id,
            title = text.first,
            desc = text.second,
            unlocked = id in unlockedAt,
            unlockedAt = unlockedAt[id],
        )
    }
}

/**
 * Website badges for the signed-in user: from GET /achievements where the server has it,
 * otherwise (404) from the earned list in GET /auth/me. Empty for guests or when offline.
 */
internal suspend fun loadWebsiteBadges(api: ApiService): List<WebsiteBadge> {
    val direct = runCatching { api.getWebsiteBadges() }.getOrNull() ?: return emptyList()
    if (direct.isSuccessful) return direct.body().orEmpty()
    if (direct.code() != 404) return emptyList()
    val me = runCatching { api.getProfile() }.getOrNull()?.takeIf { it.isSuccessful }?.body() ?: return emptyList()
    return websiteBadgesFrom(me.achievements)
}
