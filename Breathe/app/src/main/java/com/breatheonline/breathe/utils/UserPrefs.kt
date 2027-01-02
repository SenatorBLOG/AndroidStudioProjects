package com.breatheonline.breathe.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

/**
 * Shared DataStore delegate for user settings (notifications, reminder time, etc.).
 *
 * Defined here — not in ProfileScreen — so BroadcastReceivers and ViewModels
 * can access the same store without creating a duplicate instance.
 * The DataStore name intentionally matches the old private delegate in ProfileScreen.kt
 * so existing persisted values (notifications_enabled) are preserved.
 */
val Context.userPrefs: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

object UserPrefsKeys {
    val NOTIFICATIONS_ENABLED   = booleanPreferencesKey("notifications_enabled")
    val REMINDER_HOUR           = intPreferencesKey("reminder_hour")
    val REMINDER_MINUTE         = intPreferencesKey("reminder_minute")
    val DATA_COLLECTION_ENABLED = booleanPreferencesKey("data_collection_enabled")
    val ONBOARDED               = booleanPreferencesKey("onboarded")
    val GUIDANCE_MODE           = stringPreferencesKey("guidance_mode")
    // When we last asked Google Play to show the rating sheet (epoch millis)
    val REVIEW_ASKED_AT         = longPreferencesKey("review_asked_at")
    // Last pulse sensor / watch, reconnected automatically on the breathing screen
    val HR_SENSOR_ADDRESS       = stringPreferencesKey("hr_sensor_address")
    val HR_SENSOR_NAME          = stringPreferencesKey("hr_sensor_name")
}
