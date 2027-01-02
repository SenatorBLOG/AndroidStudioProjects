package com.breatheonline.breathe.ui.screens.profile

import com.composables.icons.lucide.Instagram
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Watch
import com.composables.icons.lucide.ChevronRight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.ui.res.stringResource
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.R
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.health.connect.client.PermissionController
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.breatheonline.breathe.ui.icons.LucideAppIcons
import com.breatheonline.breathe.ui.screens.Route
import com.breatheonline.breathe.utils.SessionCalculations
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.ui.theme.DayThemeColors
import com.breatheonline.breathe.ui.theme.ForestThemeColors
import com.breatheonline.breathe.ui.theme.SunsetThemeColors
import com.breatheonline.breathe.viewmodel.ProfileViewModel
import com.breatheonline.breathe.data.health.HealthConnectSync
import com.breatheonline.breathe.worker.HealthSyncWorker

private const val TAB_PROFILE    = "profile"
private const val TAB_SESSIONS   = "sessions"
private const val TAB_PROGRESS   = "progress"
private const val TAB_CHALLENGES = "challenges"
private const val TAB_DEVICES    = "devices"

// ── Entry point ───────────────────────────────────────────────────────────────

@Composable
fun ProfileScreen(
    colors: AppColors,
    navController: NavController,
    onThemeChange: (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state   by viewModel.state.collectAsState()
    val context =  LocalContext.current

    var tab           by remember { mutableStateOf(TAB_PROFILE) }
    var nickname      by rememberSaveable { mutableStateOf("") }
    var avatarSrc     by remember { mutableStateOf<String?>(null) }
    var heightCm      by rememberSaveable { mutableStateOf("") }
    var weightKg      by rememberSaveable { mutableStateOf("") }
    var age           by rememberSaveable { mutableStateOf("") }
    var gender        by rememberSaveable { mutableStateOf("") }
    var goal          by rememberSaveable { mutableStateOf("") }
    var initialized   by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val currentTheme = when (colors.primary) {
        ForestThemeColors.primary -> "Forest"
        SunsetThemeColors.primary -> "Sunset"
        DayThemeColors.primary    -> "Day"
        else                      -> "Ocean"
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) avatarSrc = uriToBase64(context, uri)
    }

    val hcPermissionsLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.clearHcPermissionsRequest()
        // Any kind of data is enough; reading in the background is optional
        if (granted.any { it in HealthConnectSync.READ_PERMISSIONS }) {
            HealthSyncWorker.schedule(context)

            viewModel.importFromHealthConnect()
        } else {
            viewModel.onHcPermissionsDenied()
        }
    }

    LaunchedEffect(state.exportFile) {
        state.exportFile?.let { file ->
            shareExport(context, file)
            viewModel.consumeExport()
        }
    }

    // Errors and "saved" notes from the view model: shown once, then cleared
    LaunchedEffect(state.error) {
        state.error?.let { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show(); viewModel.clearError() }
    }
    LaunchedEffect(state.notice) {
        state.notice?.let { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show(); viewModel.clearNotice() }
    }

    LaunchedEffect(state.accountDeleted) {
        if (state.accountDeleted) navController.navigate(Route.LOGIN) { popUpTo(0) { inclusive = true } }
    }

    LaunchedEffect(state.needsHcPermissions) {
        if (state.needsHcPermissions && state.healthConnectAvailable) {
            hcPermissionsLauncher.launch(ProfileViewModel.HC_PERMISSIONS)
        }
    }

    LaunchedEffect(state.userName, state.userEmail, state.avatar, state.height, state.weight, state.age, state.gender, state.goal) {
        if (!initialized && (state.userEmail.isNotBlank() || state.userName.isNotBlank())) {
            nickname  = state.userName
            avatarSrc = state.avatar
            heightCm  = state.height?.toString().orEmpty()
            weightKg  = state.weight?.toString().orEmpty()
            age       = state.age?.toString().orEmpty()
            gender    = state.gender.orEmpty()
            goal      = state.goal.orEmpty()
            initialized = true
        }
    }

    // Re-check integration status when returning from OAuth browser tab
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onResumeFromOAuth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val displayName = nickname.ifBlank {
        state.userName.ifBlank { state.userEmail.substringBefore("@").ifBlank { stringResource(R.string.profile_title) } }
    }
    val bmi = SessionCalculations.computeBmi(heightCm.toFloatOrNull() ?: 0f, weightKg.toFloatOrNull() ?: 0f)
    val bmiLabel = bmi?.let { SessionCalculations.bmiLabel(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineLarge, color = colors.title, modifier = Modifier.padding(horizontal = 20.dp))
        Text(stringResource(R.string.profile_subtitle_full), style = MaterialTheme.typography.bodySmall, color = colors.subtitle.copy(alpha = 0.85f), modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        Spacer(Modifier.height(18.dp))

        HeaderCard(
            colors       = colors,
            displayName  = displayName,
            email        = state.userEmail,
            avatarSrc    = avatarSrc,
            initialsText = initials(displayName),
            heightCm     = heightCm,
            weightKg     = weightKg,
            age          = age,
            goal         = goal,
            onAvatarPick = { avatarPicker.launch("image/*") },
        )

        Spacer(Modifier.height(16.dp))
        QuickNavSection(
            colors            = colors,
            navController     = navController,
            onChallengesClick = { tab = TAB_CHALLENGES },
            isPremium         = state.isPremium,
        )
        Spacer(Modifier.height(16.dp))
        TabBar(activeTab = tab, colors = colors, onSelect = { tab = it })
        Spacer(Modifier.height(16.dp))

        when (tab) {
            TAB_PROFILE    -> ProfileFormTab(
                colors = colors, displayName = displayName,
                nickname = nickname, onNicknameChange = { nickname = it.take(30) },
                heightCm = heightCm, onHeightChange = { heightCm = it.filter(Char::isDigit).take(3) },
                weightKg = weightKg, onWeightChange = { weightKg = it.filter(Char::isDigit).take(3) },
                age = age, onAgeChange = { age = it.filter(Char::isDigit).take(3) },
                gender = gender, onGenderChange = { gender = it },
                goal = goal, onGoalChange = { goal = it },
                bmi = bmi, bmiLabel = bmiLabel,
                currentTheme = currentTheme, onThemeChange = onThemeChange,
                notificationsEnabled = state.notificationsEnabled,
                reminderHour = state.reminderHour, reminderMinute = state.reminderMinute,
                reminderIsExact = state.reminderIsExact,
                onNotificationsToggle = { viewModel.setReminderEnabled(it) },
                onTimePickerOpen = { showTimePicker = true },
                dataCollectionEnabled  = state.dataCollectionEnabled,
                onDataCollectionToggle = { viewModel.setDataCollectionEnabled(it) },
                onSave = {
                    viewModel.saveProfile(
                        nickname = nickname, avatar = avatarSrc,
                        height = heightCm.toIntOrNull(), weight = weightKg.toIntOrNull(),
                        age = age, gender = gender, goal = goal,
                    )
                },
                saving = state.isSavingProfile,
            )
            TAB_SESSIONS   -> SessionsTab(colors = colors, state = state)
            TAB_PROGRESS   -> ProgressTab(colors = colors, state = state)
            TAB_CHALLENGES -> ChallengesTab(
                colors              = colors,
                availableChallenges = state.availableChallenges,
                myChallenges        = state.myChallenges,
                recommendation      = state.recommendation,
                onJoin              = { slug -> viewModel.joinChallenge(slug) },
                onCheckIn           = { id -> viewModel.checkInChallenge(id) },
                onAbandon           = { id -> viewModel.abandonChallenge(id) },
            )
            TAB_DEVICES    -> DevicesTab(
                colors              = colors,
                state               = state,
                onSync              = { viewModel.syncIntegrations() },
                onConnect           = { provider, ctx -> viewModel.connectIntegration(provider, ctx) },
                onDisconnect        = { provider -> viewModel.disconnectIntegration(provider) },
                onSyncHealthConnect = { viewModel.importFromHealthConnect() },
                onOpenHcSettings    = {
                    val intent = android.content.Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
                    context.startActivity(intent)
                },
            )
        }

        Spacer(Modifier.height(16.dp))
        AccountSection(
            colors          = colors,
            busy            = state.accountBusy,
            failed          = state.accountError,
            onPrivacyPolicy = { navController.navigate(Route.PRIVACY_POLICY) },
            onExport        = { viewModel.exportData() },
            onDelete        = { viewModel.deleteAccount() },
            password        = PasswordChangeUi(
                available = state.hasPassword,
                busy      = state.passwordBusy,
                error     = state.passwordError,
                done      = state.passwordChanged,
            ),
            onChangePassword       = viewModel::changePassword,
            onPasswordDialogClosed = viewModel::resetPasswordChange,
        )

        Spacer(Modifier.height(16.dp))

        // ── Sign out ──────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x12FF5555))
                .border(1.dp, Color(0x1FFF5555), RoundedCornerShape(16.dp))
                .clickable {
                    viewModel.logout()
                    navController.navigate(Route.LOGIN) { popUpTo(0) { inclusive = true } }
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.profile_sign_out), color = Color(0xFFFF7070), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(32.dp))
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            hour      = state.reminderHour,
            minute    = state.reminderMinute,
            onConfirm = { h, m -> viewModel.setReminderTime(h, m); showTimePicker = false },
            onDismiss = { showTimePicker = false },
        )
    }
}

// ── Header card ───────────────────────────────────────────────────────────────

@Composable
private fun HeaderCard(
    colors: AppColors,
    displayName:  String,
    email:        String,
    avatarSrc:    String?,
    initialsText: String,
    heightCm:     String,
    weightKg:     String,
    age:          String,
    goal:         String,
    onAvatarPick: () -> Unit,
) {
    val goalLabel = GOALS.firstOrNull { it.value == goal }?.let { stringResource(it.labelRes) }

    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(24.dp))
            .border(1.dp, colors.subtitle.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp).clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f))
                .clickable(onClick = onAvatarPick)
                .drawBehind {
                    val glow = size.width / 2 + 18.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to colors.glowInner.copy(alpha = 0.22f),
                            1f to Color.Transparent,
                            center = Offset(size.width / 2, size.height / 2),
                            radius = glow,
                        ),
                        radius = glow,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                !avatarSrc.isNullOrBlank() && avatarSrc.startsWith("data:image") -> {
                    val bmp = base64ToBitmap(avatarSrc)
                    if (bmp != null) Image(bmp.asImageBitmap(), stringResource(R.string.cd_avatar), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else             Text(initialsText, color = colors.primary, fontWeight = FontWeight.Bold)
                }
                !avatarSrc.isNullOrBlank() -> AsyncImage(avatarSrc, stringResource(R.string.cd_avatar), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else -> Text(initialsText, color = colors.primary, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.size(16.dp))

        Column(Modifier.weight(1f)) {
            Text(displayName, style = MaterialTheme.typography.headlineSmall, color = colors.title, fontWeight = FontWeight.SemiBold)
            Text(email,       style = MaterialTheme.typography.bodySmall,     color = colors.subtitle.copy(alpha = 0.9f))
            if (goalLabel != null) {
                Spacer(Modifier.height(8.dp))
                ProfileChip(text = goalLabel, colors = colors, active = true, icon = goalIcon(goal))
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            if (heightCm.isNotBlank()) Text("$heightCm ${stringResource(R.string.form_height_unit)}", color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
            if (weightKg.isNotBlank()) Text("$weightKg ${stringResource(R.string.form_weight_unit)}", color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
            if (age.isNotBlank())      Text(stringResource(R.string.profile_age_years, age),           color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
        }
    }
}

// ── Tab bar ───────────────────────────────────────────────────────────────────

@Composable
private fun TabBar(activeTab: String, colors: AppColors, onSelect: (String) -> Unit) {
    val tabs = listOf(
        TAB_PROFILE to stringResource(R.string.tab_profile),
        TAB_SESSIONS to stringResource(R.string.tab_sessions),
        TAB_PROGRESS to stringResource(R.string.tab_progress),
        TAB_CHALLENGES to stringResource(R.string.tab_challenges),
        TAB_DEVICES to stringResource(R.string.tab_devices),
    )
    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp).fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.subtitle.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tabs.forEach { (id, label) ->
            TabButton(active = activeTab == id, text = label, colors = colors, onClick = { onSelect(id) })
        }
    }
}

@Composable
private fun TabButton(active: Boolean, text: String, colors: AppColors, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.primary else Color.Transparent)
            .semantics { role = Role.Tab; selected = active }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text       = text,
            color      = if (active) colors.onPrimary else colors.subtitle,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontSize   = 11.sp,
        )
    }
}

// ── Reminder time picker ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    hour:      Int,
    minute:    Int,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton    = { TextButton(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) { Text(stringResource(R.string.profile_ok)) } },
        dismissButton    = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel)) } },
        title            = { Text(stringResource(R.string.profile_reminder_time_title)) },
        text             = { TimePicker(state = pickerState) },
    )
}

// ── Quick-nav section ─────────────────────────────────────────────────────────

// Each tile has its own colour so the grid doesn't read as one block of the theme colour
private val TileGold    = Color(0xFFF5B942)
private val TileCyan    = Color(0xFF38BDF8)
private val TileViolet  = Color(0xFFA78BFA)
private val TileAmber   = Color(0xFFFBBF24)
private val TileTeal    = Color(0xFF2DD4BF)
private val TilePink    = Color(0xFFF472B6)
private val TileOrange  = Color(0xFFFB923C)
private val TileGreen   = Color(0xFF4ADE80)

@Composable
private fun QuickNavSection(
    colors: AppColors,
    navController:     NavController,
    onChallengesClick: () -> Unit,
    isPremium:         Boolean = false,
) {
    Column(
        modifier            = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text          = stringResource(R.string.profile_quick_access),
            style         = MaterialTheme.typography.labelSmall,
            color         = colors.subtitle,
            letterSpacing = 1.sp,
        )
        WatchCard(colors)
        WideCard(LucideAppIcons.Sparkles, tr("Premium"), if (isPremium) tr("Active") else tr("Unlimited AI coach, sleep stories and diary insights"), TileGold, colors) { navController.navigate(Route.PREMIUM) }
        TileRow(
            { NavCard(LucideAppIcons.Globe, stringResource(R.string.profile_community_title), stringResource(R.string.profile_community_subtitle), TileCyan, colors, it) { navController.navigate(Route.GLOBE) } },
            { NavCard(LucideAppIcons.NotebookPen, stringResource(R.string.profile_journal_title), stringResource(R.string.profile_journal_subtitle), TileViolet, colors, it) { navController.navigate(Route.JOURNAL) } },
        )
        TileRow(
            { NavCard(LucideAppIcons.Trophy, stringResource(R.string.profile_achievements_title), stringResource(R.string.profile_achievements_subtitle), TileAmber, colors, it) { navController.navigate(Route.ACHIEVEMENTS) } },
            { NavCard(LucideAppIcons.CircleHelp, stringResource(R.string.profile_help_faq_title), stringResource(R.string.profile_help_faq_subtitle), TileTeal, colors, it) { navController.navigate(Route.FAQ) } },
        )
        TileRow(
            { NavCard(LucideAppIcons.Music4, stringResource(R.string.profile_music_title), stringResource(R.string.profile_music_subtitle), TilePink, colors, it) { navController.navigate(Route.MUSIC) } },
            { NavCard(LucideAppIcons.Trophy, stringResource(R.string.leaderboard_title), stringResource(R.string.leaderboard_subtitle), TileOrange, colors, it) { navController.navigate(Route.LEADERBOARD) } },
        )
        WideCard(LucideAppIcons.Trophy, stringResource(R.string.profile_challenges_title), stringResource(R.string.profile_challenges_subtitle), TileGreen, colors, onChallengesClick)
        val context = androidx.compose.ui.platform.LocalContext.current
        InstagramCard(colors) { com.breatheonline.breathe.ui.components.openInstagram(context, "profile") }
    }
}

/** Two tiles side by side, always the same height whatever their text. */
@Composable
private fun TileRow(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(
        modifier              = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        left(Modifier.weight(1f).fillMaxHeight())
        right(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun NavCard(
    icon:     ImageVector,
    title:    String,
    subtitle: String,
    accent:   Color,
    colors:   AppColors,
    modifier: Modifier = Modifier,
    onClick:  () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), colors.surface, colors.surface)))
            .border(1.dp, accent.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            modifier         = Modifier.size(40.dp).background(accent.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(10.dp))
        Text(title,    color = colors.title,                        fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        Text(subtitle, color = colors.subtitle.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
    }
}

/** Full-width tile: icon on the left, text beside it, so it isn't a tall empty box. */
@Composable
private fun WideCard(icon: ImageVector, title: String, subtitle: String, accent: Color, colors: AppColors, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.18f), colors.surface)))
            .border(1.dp, accent.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(Modifier.size(44.dp).background(accent.copy(alpha = 0.18f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.subtitle, modifier = Modifier.size(18.dp))
    }
}

/** Watch status with a beating heart; opens the pulse sheet (search + per-brand instructions). */
@Composable
private fun WatchCard(colors: AppColors, viewModel: com.breatheonline.breathe.viewmodel.HeartRateViewModel = androidx.hilt.navigation.compose.hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val watch by viewModel.watchPulse.collectAsState()
    var open by remember { mutableStateOf(false) }
    val live = state.status == com.breatheonline.breathe.data.ble.SensorStatus.CONNECTED && state.bpm != null
    val red = com.breatheonline.breathe.ui.components.PulseRed
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(red.copy(alpha = 0.22f), Color(0xFF7C3AED).copy(alpha = 0.14f), colors.surface)))
            .border(1.dp, red.copy(alpha = 0.30f), shape)
            .clickable { open = true }
            .padding(16.dp),
    ) {
        Box(Modifier.size(44.dp).background(red.copy(alpha = 0.18f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(Lucide.Watch, contentDescription = null, tint = red, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = when {
                    live          -> tr("Watch connected")
                    watch != null -> watch!!.brand ?: tr("Watch")
                    else          -> tr("Connect your watch")
                },
                color = colors.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = when {
                    live          -> tr("Live pulse") + " · " + tr("%1\$s bpm", state.bpm!!)
                    watch != null -> tr("Last pulse from your watch app: %1\$s bpm", watch!!.bpm)
                    else          -> tr("See your pulse while you breathe: Garmin, Xiaomi, Amazfit, Huawei or a chest strap")
                },
                color = colors.subtitle, style = MaterialTheme.typography.labelSmall,
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.subtitle, modifier = Modifier.size(18.dp))
    }
    if (open) com.breatheonline.breathe.ui.components.PulseSheet(colors, viewModel) { open = false }
}

/** Instagram in its own colours, so it stands out from the app tiles. */
@Composable
private fun InstagramCard(colors: AppColors, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val ig = listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976), Color(0xFF962FBF), Color(0xFF4F5BD5))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFFD62976).copy(alpha = 0.20f), Color(0xFF4F5BD5).copy(alpha = 0.14f), colors.surface)))
            .border(1.dp, Color(0xFFD62976).copy(alpha = 0.30f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(Modifier.size(44.dp).background(Brush.linearGradient(ig), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(Lucide.Instagram, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.instagram_title), color = colors.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
            Text(com.breatheonline.breathe.ui.components.INSTAGRAM_HANDLE + " · " + stringResource(R.string.instagram_subtitle), color = colors.subtitle, style = MaterialTheme.typography.labelSmall)
        }
    }
}

// ── Pure helpers ──────────────────────────────────────────────────────────────

private fun initials(name: String): String =
    name.trim().split("\\s+".toRegex()).take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

private fun goalIcon(goal: String): ImageVector = when (goal) {
    "sleep" -> LucideAppIcons.MoonStar
    "stress" -> LucideAppIcons.Wind
    "focus" -> LucideAppIcons.Target
    "energy" -> LucideAppIcons.Zap
    "general" -> LucideAppIcons.Waves
    else -> LucideAppIcons.Sparkles
}

private fun uriToBase64(c: Context, u: Uri): String? = runCatching {
    val bytes = c.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: return null
    "data:image/jpeg;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
}.getOrNull()

private fun base64ToBitmap(b: String) = runCatching {
    val bytes = Base64.decode(b.substringAfter("base64,"), Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}.getOrNull()
