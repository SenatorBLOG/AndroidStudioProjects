package com.breatheonline.breathe.ui.components

import com.breatheonline.breathe.utils.tr
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.unescapeHtml
import com.breatheonline.breathe.viewmodel.CommentsState

private const val MAX_COMMENT = 300   // server limit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    state: CommentsState,
    myUserId: String?,
    colors: AppColors,
    onSend: (String) -> Unit,
    onDelete: (commentId: String) -> Unit,
    onLike: (commentId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    // Clear the field only once the comment is really on the server
    var countBeforeSend by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.isSending) {
        val before = countBeforeSend
        if (!state.isSending && before != null) {
            if ((state.items?.size ?: 0) > before) text = ""
            countBeforeSend = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor   = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.comments_title), style = MaterialTheme.typography.titleLarge, color = colors.title)

            Box(Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 360.dp), contentAlignment = Alignment.Center) {
                val comments = state.items
                when {
                    comments == null   -> CircularProgressIndicator(color = colors.primary)
                    comments.isEmpty() -> Text(
                        stringResource(R.string.comments_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.subtitle,
                    )
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        items(comments, key = { it.id }) { comment ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text       = (comment.author?.name ?: comment.author?.username)?.unescapeHtml()
                                            ?: stringResource(R.string.globe_author_fallback),
                                        style      = MaterialTheme.typography.labelMedium,
                                        color      = colors.title,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(comment.text, style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = myUserId != null, onClickLabel = tr("Like")) { onLike(comment.id) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        if (comment.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = null,
                                        tint = if (comment.likedByMe) Color(0xFFF87171) else colors.subtitle,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    if (comment.likeCount > 0) Text(" ${comment.likeCount}", style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
                                }
                                if (myUserId != null && comment.author?.id == myUserId) {
                                    IconButton(onClick = { onDelete(comment.id) }) {
                                        Icon(Icons.Filled.Delete, stringResource(R.string.comments_delete), tint = colors.subtitle)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (myUserId != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                    OutlinedTextField(
                        value         = text,
                        onValueChange = { text = it.take(MAX_COMMENT) },
                        textStyle     = MaterialTheme.typography.bodyMedium.copy(color = colors.title),
                        placeholder   = { Text(stringResource(R.string.comments_hint), style = MaterialTheme.typography.bodySmall) },
                        maxLines      = 4,
                        modifier      = Modifier.weight(1f),
                    )
                    val canSend = text.isNotBlank() && state.items != null && !state.isSending
                    IconButton(
                        enabled = canSend,
                        onClick = { countBeforeSend = state.items?.size ?: 0; onSend(text) },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.support_send),
                            tint = if (canSend) colors.primary else colors.subtitle,
                        )
                    }
                }
            }
        }
    }
}
