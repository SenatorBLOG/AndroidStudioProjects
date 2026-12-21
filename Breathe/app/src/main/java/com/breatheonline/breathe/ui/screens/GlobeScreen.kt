package com.breatheonline.breathe.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.models.PostDto
import com.breatheonline.breathe.ui.components.CommentsSheet
import com.breatheonline.breathe.ui.icons.LucideAppIcons
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.utils.unescapeHtml
import com.breatheonline.breathe.viewmodel.GlobePinsViewModel
import com.breatheonline.breathe.viewmodel.PostsStatus
import com.breatheonline.breathe.viewmodel.PostsViewModel
import java.time.Duration
import java.time.Instant
import kotlin.math.absoluteValue

// ── Constants ─────────────────────────────────────────────────────────────────

private val FILTER_CATS = listOf(
    "all"         to "All",
    "experience"  to "Experience",
    "question"    to "Question",
    "achievement" to "Achievement",
    "tip"         to "Tip",
)

private val COMPOSE_CATS = listOf(
    "experience"  to "Experience",
    "question"    to "Question",
    "achievement" to "Achievement",
    "tip"         to "Tip",
)

private val AVATAR_COLORS = listOf(
    Color(0xFF7C6EF8), Color(0xFFE879F9), Color(0xFF34D399),
    Color(0xFFFBBF24), Color(0xFF60A5FA), Color(0xFFF87171),
)

internal val TECHNIQUE_LABELS = mapOf(
    "box"       to "Box",
    "4-7-8"     to "4-7-8",
    "wim-hof"   to "Wim Hof",
    "coherent"  to "Coherent",
    "belly"     to "Belly",
    "alternate" to "Alternate",
    "other"     to "Other",
)

private val TECHNIQUE_COLORS = mapOf(
    "box"       to Color(0xFF3A82F7),
    "4-7-8"     to Color(0xFF7AC4FF),
    "wim-hof"   to Color(0xFFFF9A5C),
    "coherent"  to Color(0xFF4ADE80),
    "belly"     to Color(0xFFFFD97D),
    "alternate" to Color(0xFFC084FC),
    "other"     to Color(0xFF94A3B8),
)

internal val FILTER_TECHS = listOf("all" to "All") +
    TECHNIQUE_LABELS.entries.map { it.key to it.value }

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun catColor(cat: String): Color = when (cat) {
    "experience"  -> Color(0xFF7C6EF8)
    "question"    -> Color(0xFFFB923C)
    "achievement" -> Color(0xFF4ADE80)
    "tip"         -> Color(0xFF38BDF8)
    else          -> Color(0xFF7C6EF8)
}

private fun avatarColor(name: String): Color =
    AVATAR_COLORS[name.hashCode().absoluteValue % AVATAR_COLORS.size]

internal fun timeAgo(iso: String): String = try {
    val secs = Duration.between(Instant.parse(iso), Instant.now()).seconds
    when {
        secs < 60     -> "just now"
        secs < 3_600  -> tr("%1\$sm ago", secs / 60)
        secs < 86_400 -> tr("%1\$sh ago", secs / 3_600)
        else          -> tr("%1\$sd ago", secs / 86_400)
    }
} catch (_: Exception) { "" }

private fun authorName(post: PostDto, fallback: String): String =
    post.author?.name?.takeIf { it.isNotBlank() }?.unescapeHtml()
        ?: post.author?.username?.takeIf { it.isNotBlank() }
        ?: fallback

internal fun techColor(tech: String): Color = TECHNIQUE_COLORS[tech] ?: Color(0xFF94A3B8)
internal fun techLabel(tech: String): String = TECHNIQUE_LABELS[tech]?.let { tr(it) } ?: tech.replaceFirstChar { it.uppercase() }
internal fun techIcon(tech: String): ImageVector = when (tech) {
    "box" -> LucideAppIcons.MapPin
    "4-7-8" -> LucideAppIcons.MoonStar
    "wim-hof" -> LucideAppIcons.Zap
    "coherent" -> LucideAppIcons.Heart
    "belly" -> LucideAppIcons.Waves
    "alternate" -> LucideAppIcons.Leaf
    else -> LucideAppIcons.Wind
}

private fun postCategoryIcon(cat: String): ImageVector = when (cat) {
    "experience" -> LucideAppIcons.Sparkles
    "question" -> LucideAppIcons.CircleHelp
    "achievement" -> LucideAppIcons.Trophy
    "tip" -> LucideAppIcons.Lightbulb
    else -> LucideAppIcons.MessageCircle
}

// ── Screen ────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobeScreen(
    colors:  AppColors,
    postsVm: PostsViewModel     = hiltViewModel(),
    pinsVm:  GlobePinsViewModel = hiltViewModel(),
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
    ) {
        // ── Header ────────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 8.dp),
        ) {
            Text(
                text          = stringResource(R.string.globe_community_label),
                style         = MaterialTheme.typography.labelSmall,
                color         = colors.primary,
                fontWeight    = FontWeight.SemiBold,
                letterSpacing = 4.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text       = stringResource(R.string.globe_share_journey),
                style      = MaterialTheme.typography.headlineMedium,
                color      = colors.title,
                fontWeight = FontWeight.Light,
            )
        }

        // ── Tab bar ───────────────────────────────────────────────────────────
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor   = colors.background,
            contentColor     = colors.primary,
            indicator = { tabPositions ->
                SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color    = colors.primary,
                )
            },
            divider  = {},
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick  = { selectedTab = 0 },
                text = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = LucideAppIcons.MessageCircle,
                            contentDescription = null,
                            tint = if (selectedTab == 0) colors.primary else colors.subtitle,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.globe_tab_posts),
                            fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedTab == 0) colors.primary else colors.subtitle,
                        )
                    }
                },
            )
            Tab(
                selected = selectedTab == 1,
                onClick  = { selectedTab = 1 },
                text = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = LucideAppIcons.Globe,
                            contentDescription = null,
                            tint = if (selectedTab == 1) colors.primary else colors.subtitle,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.globe_tab_spots),
                            fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedTab == 1) colors.primary else colors.subtitle,
                        )
                    }
                },
            )
        }

        // ── Tab content ───────────────────────────────────────────────────────
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (selectedTab) {
                0 -> PostsTab(colors = colors, viewModel = postsVm)
                1 -> SpotsTab(colors = colors, viewModel = pinsVm)
            }
        }
    }
}

// ── Posts tab ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostsTab(
    colors:    AppColors,
    viewModel: PostsViewModel,
) {
    val state     by viewModel.state.collectAsState()
    val listState  = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val info        = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= info.totalItemsCount - 4 && info.totalItemsCount > 0
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    var showCompose by rememberSaveable { mutableStateOf(false) }
    var composeText by rememberSaveable { mutableStateOf("") }
    var composeCat  by rememberSaveable { mutableStateOf("experience") }

    val context = LocalContext.current
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.consumeSnackbar()
        }
    }

    state.comments?.let { comments ->
        CommentsSheet(
            state     = comments,
            myUserId  = state.myUserId,
            colors    = colors,
            onSend    = viewModel::sendComment,
            onDelete  = viewModel::deleteComment,
            onLike    = viewModel::toggleCommentLike,
            onDismiss = viewModel::closeComments,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state          = listState,
            modifier       = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
        ) {
            item {
                LazyRow(
                    contentPadding        = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier              = Modifier.padding(bottom = 12.dp, top = 8.dp),
                ) {
                    items(FILTER_CATS) { (key, label) ->
                        val selected = state.selectedCat == key && state.selectedTag == null
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .background(
                                    color = if (selected) colors.primary else colors.surface,
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .clickable { viewModel.setTag(null); viewModel.setCategory(key) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text       = tr(label),
                                style      = MaterialTheme.typography.labelMedium,
                                color      = if (selected) colors.onPrimary else colors.subtitle,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
            item {
                val tags = state.selectedTag?.let { listOf(it) } ?: state.popularTags
                if (tags.isNotEmpty()) LazyRow(
                    contentPadding        = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier              = Modifier.padding(bottom = 8.dp),
                ) {
                    items(tags) { tag ->
                        val selected = tag == state.selectedTag
                        Text(
                            text = if (selected) "#$tag  ✕" else "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimary else colors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) colors.primary else colors.primary.copy(alpha = 0.10f))
                                .clickable(onClickLabel = if (selected) tr("Show all posts") else tr("Show posts with this tag")) {
                                    viewModel.setTag(if (selected) null else tag)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }


            when (val status = state.status) {
                is PostsStatus.Loading -> {
                    items(5) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .fillMaxWidth()
                                .height(120.dp)
                                .background(
                                    color = colors.surface.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(18.dp),
                                ),
                        )
                    }
                }
                is PostsStatus.Error -> {
                    item {
                        Column(
                            modifier            = Modifier.fillMaxWidth().padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text      = status.message,
                                style     = MaterialTheme.typography.bodySmall,
                                color     = colors.subtitle,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = viewModel::load) {
                                Text(stringResource(R.string.btn_retry), color = colors.primary)
                            }
                        }
                    }
                }
                is PostsStatus.Empty -> {
                    item {
                        Column(
                            modifier            = Modifier.fillMaxWidth().padding(vertical = 60.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector        = Icons.Default.Forum,
                                contentDescription = null,
                                tint               = colors.subtitle,
                                modifier           = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.globe_no_posts), style = MaterialTheme.typography.bodyMedium, color = colors.subtitle)
                            Text(
                                text     = tr("Be the first to share!"),
                                style    = MaterialTheme.typography.bodySmall,
                                color    = colors.label,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
                is PostsStatus.Success -> {
                    items(state.posts, key = { it.id }) { post ->
                        PostCard(
                            post     = post,
                            colors   = colors,
                            isMine   = state.myUserId != null && post.author?.id == state.myUserId,
                            onLike   = { viewModel.toggleLike(post.id) },
                            onComments = { viewModel.openComments(post.id) },
                            onReport = { viewModel.reportPost(post.id) },
                            onBlock  = { post.author?.id?.let(viewModel::blockUser) },
                            onDelete = { viewModel.deletePost(post.id) },
                            onTag    = viewModel::setTag,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (state.isLoadingMore) {
                item {
                    Box(
                        modifier         = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color       = colors.primary,
                            strokeWidth = 2.dp,
                            modifier    = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick        = { showCompose = true },
            containerColor = colors.primary,
            contentColor   = colors.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.globe_new_post))
        }
    }

    if (showCompose) {
        ModalBottomSheet(
            onDismissRequest = {
                showCompose = false
                composeText = ""
                composeCat  = "experience"
            },
            sheetState     = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            dragHandle     = { BottomSheetDefaults.DragHandle(color = colors.subtitle.copy(alpha = 0.4f)) },
        ) {
            ComposePostSheet(
                colors    = colors,
                text      = composeText,
                onText    = { composeText = it },
                category  = composeCat,
                onCat     = { composeCat = it },
                isPosting = state.isPosting,
                onPost    = {
                    if (composeText.isNotBlank()) {
                        viewModel.createPost(composeText, composeCat)
                        showCompose = false
                        composeText = ""
                        composeCat  = "experience"
                    }
                },
            )
        }
    }
}

// ── Post card ─────────────────────────────────────────────────────────────────

@Composable
private fun PostCard(
    post:     PostDto,
    colors:   AppColors,
    isMine:   Boolean,
    onLike:   () -> Unit,
    onComments: () -> Unit,
    onReport: () -> Unit,
    onBlock:  () -> Unit,
    onDelete: () -> Unit,
    onTag:    (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name    = authorName(post, stringResource(R.string.globe_author_fallback))
    val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val cc      = catColor(post.category)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(avatarColor(name)),
            ) {
                Text(
                    text       = initial,
                    style      = MaterialTheme.typography.labelMedium,
                    color      = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text       = name,
                    style      = MaterialTheme.typography.bodySmall,
                    color      = colors.title,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text  = timeAgo(post.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.subtitle,
                )
            }
            Box(
                modifier = Modifier
                    .background(cc.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text       = tr(post.category.replaceFirstChar { it.uppercase() }),
                    style      = MaterialTheme.typography.labelSmall,
                    color      = cc,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            PostMenu(isMine, colors, onReport, onBlock, onDelete)
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text     = post.text.unescapeHtml(),
            style    = MaterialTheme.typography.bodySmall,
            color    = colors.title,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
        )

        if (post.tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                post.tags.take(4).forEach { tag ->
                    Text(
                        text  = "#$tag",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary.copy(alpha = 0.8f),
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onTag(tag) }.padding(horizontal = 2.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            val heartColor by animateColorAsState(
                targetValue = if (post.likedByMe) Color(0xFFF87171) else colors.subtitle,
                label       = "heart",
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier          = Modifier.clickable(onClick = onLike),
            ) {
                Icon(
                    imageVector        = if (post.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(R.string.globe_like),
                    tint               = heartColor,
                    modifier           = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text  = "${post.likeCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = heartColor,
                )
            }
            Spacer(Modifier.width(16.dp))
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier              = Modifier.clickable(onClick = onComments),
            ) {
                Icon(
                    imageVector = LucideAppIcons.MessageCircle,
                    contentDescription = stringResource(R.string.comments_title),
                    tint = colors.subtitle,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${post.commentCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.subtitle,
                )
            }
        }
    }
}

@Composable
private fun PostMenu(
    isMine: Boolean,
    colors: AppColors,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.MoreVert, stringResource(R.string.post_menu), tint = colors.subtitle, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            val actions = if (isMine) listOf(R.string.post_delete to onDelete)
                          else listOf(R.string.post_report to onReport, R.string.post_block to onBlock)
            actions.forEach { (labelRes, action) ->
                DropdownMenuItem(
                    text    = { Text(stringResource(labelRes), color = colors.title, style = MaterialTheme.typography.bodyMedium) },
                    onClick = { open = false; action() },
                )
            }
        }
    }
}

// ── Globe stat badge ──────────────────────────────────────────────────────────

// ── Compose post sheet ────────────────────────────────────────────────────────

@Composable
private fun ComposePostSheet(
    colors:    AppColors,
    text:      String,
    onText:    (String) -> Unit,
    category:  String,
    onCat:     (String) -> Unit,
    isPosting: Boolean,
    onPost:    () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
    ) {
        Text(
            text       = stringResource(R.string.globe_new_post),
            style      = MaterialTheme.typography.titleMedium,
            color      = colors.title,
            fontWeight = FontWeight.SemiBold,
            modifier   = Modifier.padding(bottom = 16.dp),
        )

        OutlinedTextField(
            value         = text,
            onValueChange = { if (it.length <= 600) onText(it) },
            placeholder   = { Text(stringResource(R.string.globe_whats_on_mind), color = colors.subtitle) },
            modifier      = Modifier.fillMaxWidth().height(140.dp),
            maxLines      = 6,
            colors        = outlineFieldColors(colors),
        )

        Text(
            text     = "${text.length}/600",
            style    = MaterialTheme.typography.labelSmall,
            color    = colors.subtitle,
            modifier = Modifier.align(Alignment.End).padding(top = 4.dp, bottom = 16.dp),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(COMPOSE_CATS) { (key, label) ->
                val selected = category == key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            color = if (selected) colors.primary else Color.Transparent,
                            shape = RoundedCornerShape(20.dp),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) colors.primary else colors.subtitle.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(20.dp),
                        )
                        .clickable { onCat(key) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = postCategoryIcon(key),
                            contentDescription = null,
                            tint = if (selected) colors.onPrimary else colors.subtitle,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tr(label),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimary else colors.subtitle,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick  = onPost,
            enabled  = text.isNotBlank() && !isPosting,
            modifier = Modifier.fillMaxWidth(),
            colors   = ButtonDefaults.buttonColors(
                containerColor         = colors.primary,
                contentColor           = colors.onPrimary,
                disabledContainerColor = colors.primary.copy(alpha = 0.4f),
            ),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (isPosting) {
                CircularProgressIndicator(
                    color       = colors.onPrimary,
                    strokeWidth = 2.dp,
                    modifier    = Modifier.size(18.dp),
                )
            } else {
                Text(stringResource(R.string.globe_post_button), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun outlineFieldColors(colors: AppColors) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = colors.primary,
    unfocusedBorderColor = colors.subtitle.copy(alpha = 0.3f),
    focusedTextColor     = colors.title,
    unfocusedTextColor   = colors.title,
    focusedLabelColor    = colors.primary,
    cursorColor          = colors.primary,
)

