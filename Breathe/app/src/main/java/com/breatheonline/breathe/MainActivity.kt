package com.breatheonline.breathe

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.content.Intent
import com.breatheonline.breathe.widget.OpenTarget
import kotlinx.coroutines.flow.MutableStateFlow
import com.breatheonline.breathe.ui.screens.AppNavGraph
import com.breatheonline.breathe.ui.screens.Route
import com.breatheonline.breathe.ui.theme.BreatheTheme
import com.breatheonline.breathe.ui.theme.DayThemeColors
import com.breatheonline.breathe.ui.theme.ForestThemeColors
import com.breatheonline.breathe.ui.theme.OceanThemeColors
import com.breatheonline.breathe.ui.theme.SunsetThemeColors
import com.breatheonline.breathe.utils.AuthEventBus
import androidx.lifecycle.lifecycleScope
import com.breatheonline.breathe.data.health.HealthConnectSync
import javax.inject.Inject
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private val HEALTH_RATIONALE_ACTIONS = setOf(
    "android.intent.action.VIEW_PERMISSION_USAGE",          // Android 14+
    "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE",    // Android 13 and older
)

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var healthSync: HealthConnectSync
    @Inject lateinit var premium: com.breatheonline.breathe.data.repository.PremiumRepository
    @Inject lateinit var billing: com.breatheonline.breathe.billing.BillingClientWrapper
    @Inject lateinit var tokenManager: com.breatheonline.breathe.utils.TokenManager

    /** A screen the widget or a launcher shortcut asked for, opened once the user is past sign-in. */
    private val pendingOpen = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        OpenTarget.routeFor(intent.getStringExtra(OpenTarget.EXTRA))?.let { pendingOpen.value = it }
    }

    override fun onStart() {
        super.onStart()
        // Keeps the website's health numbers current; quiet when not allowed or synced recently
        lifecycleScope.launch { runCatching { healthSync.syncIfDue() } }
        // Premium: read it from the account, and hand any purchase the server hasn't confirmed yet
        if (tokenManager.isLoggedIn()) lifecycleScope.launch {
            runCatching { premium.refresh() }
            runCatching { billing.syncOwned() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Health Connect opens the app to show how health data is used
        val startDestination =
            if (intent?.action in HEALTH_RATIONALE_ACTIONS) Route.PRIVACY_POLICY else Route.SPLASH
        if (savedInstanceState == null) pendingOpen.value = OpenTarget.routeFor(intent?.getStringExtra(OpenTarget.EXTRA))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val context       = LocalContext.current
            val themeKey      = stringPreferencesKey("theme")
            val navController = rememberNavController()

            val currentTheme by context.dataStore.data
                .map { prefs -> prefs[themeKey] ?: "Ocean" }
                .collectAsState(initial = "Ocean")

            val colors = when (currentTheme) {
                "Forest" -> ForestThemeColors
                "Sunset" -> SunsetThemeColors
                "Day"    -> DayThemeColors
                else     -> OceanThemeColors
            }

            BreatheTheme(colors) {
                // Redirect to login whenever the API returns 401
                LaunchedEffect(Unit) {
                    AuthEventBus.events.collect {
                        navController.navigate(Route.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                // Widget / shortcut: wait until splash and sign-in are done, then open the screen once
                val open by pendingOpen.collectAsState()
                val entry by navController.currentBackStackEntryAsState()
                val route = entry?.destination?.route
                LaunchedEffect(open, route) {
                    val target = open ?: return@LaunchedEffect
                    if (route == null || route in setOf(Route.SPLASH, Route.ONBOARDING, Route.LOGIN, Route.REGISTER)) return@LaunchedEffect
                    pendingOpen.value = null
                    navController.navigate(target) { launchSingleTop = true }
                }

                AppNavGraph(
                    navController = navController,
                    colors        = colors,
                    startDestination = startDestination,
                    onThemeChange = { newTheme ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            context.dataStore.edit { it[themeKey] = newTheme }
                        }
                    },
                )
            }
        }
    }
}
