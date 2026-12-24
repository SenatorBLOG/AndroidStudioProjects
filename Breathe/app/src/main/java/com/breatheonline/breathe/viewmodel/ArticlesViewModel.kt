package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.userMessage
import com.breatheonline.breathe.utils.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.CommentDto
import com.breatheonline.breathe.data.models.CreateCommentRequest
import com.breatheonline.breathe.data.models.CreatePostRequest
import com.breatheonline.breathe.data.models.PostDto
import com.breatheonline.breathe.data.models.ReportRequest
import com.breatheonline.breathe.utils.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── Status ────────────────────────────────────────────────────────────────────

sealed interface PostsStatus {
    data object Loading : PostsStatus
    data object Empty   : PostsStatus
    data object Success : PostsStatus
    data class  Error(val message: String) : PostsStatus
}

// ── UI state ──────────────────────────────────────────────────────────────────

data class PostsUiState(
    val posts:           List<PostDto> = emptyList(),
    val status:          PostsStatus   = PostsStatus.Loading,
    val selectedCat:     String        = "all",
    val selectedTag:     String?       = null,
    val popularTags:     List<String>  = emptyList(),
    val currentPage:     Int           = 1,
    val totalPages:      Int           = 1,
    val isLoadingMore:   Boolean       = false,
    val isPosting:       Boolean       = false,
    val snackbarMessage: String?       = null,
    val myUserId:        String?       = null,
    val comments:        CommentsState? = null,
)

/** The open comment thread. [items] is null while loading. */
data class CommentsState(
    val postId:    String,
    val items:     List<CommentDto>? = null,
    val isSending: Boolean           = false,
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class PostsViewModel @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _state = MutableStateFlow(PostsUiState(myUserId = tokenManager.userId()))
    val state: StateFlow<PostsUiState> = _state.asStateFlow()

    // The server keeps the block list but does not filter the feed by it
    private var blockedUsers: Set<String> = emptySet()

    init {
        load()
        viewModelScope.launch {
            val tags = runCatching { apiService.getCommunitySidebar().body()?.topTags }.getOrNull().orEmpty()
            _state.update { it.copy(popularTags = tags.filter { t -> t.isNotBlank() }.take(10)) }
        }
    }

    /** Shows only posts with this tag; null shows all again. */
    fun setTag(tag: String?) {
        if (_state.value.selectedTag == tag) return
        _state.update { it.copy(selectedTag = tag) }
        load()
    }

    fun toggleCommentLike(commentId: String) {
        val postId = _state.value.comments?.postId ?: return
        viewModelScope.launch {
            val result = runCatching { apiService.toggleCommentLike(postId, commentId) }.getOrNull()?.takeIf { it.isSuccessful }?.body()
                ?: return@launch _state.update { it.copy(snackbarMessage = tr("Could not like the comment. Try again.")) }
            updateComments(postId) { c ->
                c.copy(items = c.items?.map { if (it.id == commentId) it.copy(likeCount = result.likeCount, likedByMe = result.likedByMe) else it })
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(status = PostsStatus.Loading, currentPage = 1) }
            loadBlockedUsers()
            fetchPage(1, reset = true)
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.isLoadingMore || s.currentPage >= s.totalPages) return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            fetchPage(s.currentPage + 1, reset = false)
        }
    }

    fun setCategory(cat: String) {
        if (_state.value.selectedCat == cat) return
        _state.update { it.copy(selectedCat = cat) }
        load()
    }

    fun toggleLike(postId: String) {
        val original = _state.value.posts.find { it.id == postId } ?: return
        _state.update { s ->
            s.copy(posts = s.posts.map { p ->
                if (p.id == postId) p.copy(
                    likedByMe = !p.likedByMe,
                    likeCount = if (!p.likedByMe) p.likeCount + 1 else p.likeCount - 1,
                ) else p
            })
        }
        viewModelScope.launch {
            val body = runCatching { apiService.togglePostLike(postId) }.getOrNull()?.takeIf { it.isSuccessful }?.body()
            _state.update { s ->
                if (body == null) s.copy(
                    posts           = s.posts.map { p -> if (p.id == postId) original else p },
                    snackbarMessage = tr("Could not like the post. Try again."),
                ) else s.copy(posts = s.posts.map { p ->
                    if (p.id == postId) p.copy(likedByMe = body.likedByMe, likeCount = body.likeCount) else p
                })
            }
        }
    }

    fun createPost(text: String, category: String) {
        viewModelScope.launch {
            _state.update { it.copy(isPosting = true) }
            runCatching {
                apiService.createPost(CreatePostRequest(text = text.trim(), category = category))
            }
                .onSuccess { resp ->
                    if (resp.isSuccessful) {
                        val post = resp.body()
                        _state.update {
                            it.copy(
                                posts     = listOfNotNull(post) + it.posts,
                                status    = PostsStatus.Success,
                                isPosting = false,
                            )
                        }
                    } else {
                        _state.update { it.copy(isPosting = false, snackbarMessage = tr("Could not publish the post. Try again.")) }
                    }
                }
                .onFailure {
                    _state.update { it.copy(isPosting = false, snackbarMessage = tr("Could not publish the post. Try again.")) }
                }
        }
    }

    fun reportPost(postId: String) {
        viewModelScope.launch {
            runCatching { check(apiService.reportPost(postId, ReportRequest()).isSuccessful) }
                .onSuccess { _state.update { it.copy(snackbarMessage = tr("Report submitted. Thank you.")) } }
                .onFailure { _state.update { it.copy(snackbarMessage = tr("Could not submit report. Try again.")) } }
        }
    }

    fun blockUser(userId: String) {
        viewModelScope.launch {
            runCatching { check(apiService.blockUser(userId).isSuccessful) }
                .onSuccess {
                    blockedUsers = blockedUsers + userId
                    _state.update { s ->
                        s.copy(
                            posts           = s.posts.filter { it.author?.id != userId },
                            snackbarMessage = tr("User blocked. You won't see their posts."),
                        )
                    }
                }
                .onFailure { _state.update { it.copy(snackbarMessage = tr("Could not block user. Try again.")) } }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            runCatching { check(apiService.deletePost(postId).isSuccessful) }
                .onSuccess { _state.update { s -> s.copy(posts = s.posts.filter { it.id != postId }) } }
                .onFailure { _state.update { it.copy(snackbarMessage = tr("Could not delete the post. Try again.")) } }
        }
    }

    // ── Comments ──────────────────────────────────────────────────────────────

    fun openComments(postId: String) {
        _state.update { it.copy(comments = CommentsState(postId)) }
        viewModelScope.launch {
            val items = runCatching { apiService.getComments(postId) }.getOrNull()
                ?.takeIf { it.isSuccessful }?.body()
            updateComments(postId) { it.copy(items = items.orEmpty().filter { c -> c.author?.id !in blockedUsers }) }
            if (items == null) _state.update { it.copy(snackbarMessage = tr("Could not load comments. Try again.")) }
        }
    }

    fun closeComments() = _state.update { it.copy(comments = null) }

    fun sendComment(text: String) {
        val postId = _state.value.comments?.takeIf { !it.isSending }?.postId ?: return
        updateComments(postId) { it.copy(isSending = true) }
        viewModelScope.launch {
            val created = runCatching { apiService.createComment(postId, CreateCommentRequest(text.trim())) }
                .getOrNull()?.takeIf { it.isSuccessful }?.body()
            updateComments(postId) { it.copy(isSending = false, items = it.items.orEmpty() + listOfNotNull(created)) }
            if (created != null) changeCommentCount(postId, +1)
            else _state.update { it.copy(snackbarMessage = tr("Could not send the comment. Try again.")) }
        }
    }

    fun deleteComment(commentId: String) {
        val postId = _state.value.comments?.postId ?: return
        viewModelScope.launch {
            runCatching { check(apiService.deleteComment(postId, commentId).isSuccessful) }
                .onSuccess {
                    updateComments(postId) { it.copy(items = it.items?.filter { c -> c.id != commentId }) }
                    changeCommentCount(postId, -1)
                }
                .onFailure { _state.update { it.copy(snackbarMessage = tr("Could not delete the comment. Try again.")) } }
        }
    }

    /** Ignores late responses for a thread that is no longer open. */
    private fun updateComments(postId: String, change: (CommentsState) -> CommentsState) =
        _state.update { s -> if (s.comments?.postId == postId) s.copy(comments = change(s.comments)) else s }

    private fun changeCommentCount(postId: String, delta: Int) = _state.update { s ->
        s.copy(posts = s.posts.map { if (it.id == postId) it.copy(commentCount = it.commentCount + delta) else it })
    }

    private suspend fun loadBlockedUsers() {
        if (!tokenManager.isLoggedIn()) return
        runCatching { apiService.getProfile().body()?.blockedUsers }.getOrNull()?.let { blockedUsers = it.toSet() }
    }

    fun consumeSnackbar() { _state.update { it.copy(snackbarMessage = null) } }

    // ── Internal ──────────────────────────────────────────────────────────────

    private suspend fun fetchPage(page: Int, reset: Boolean) {
        val cat = _state.value.selectedCat.takeIf { it != "all" }
        runCatching { apiService.getPosts(category = cat, tag = _state.value.selectedTag, page = page) }
            .onSuccess { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body()
                    if (body == null) {
                        _state.update {
                            it.copy(status = if (reset) PostsStatus.Error(tr("Server error. Please try again later.")) else it.status, isLoadingMore = false)
                        }
                    } else {
                        val page   = body.posts.filter { it.author?.id !in blockedUsers }
                        val merged = if (reset) page else (_state.value.posts + page).distinctBy { it.id }
                        _state.update {
                            it.copy(
                                posts         = merged,
                                status        = if (merged.isEmpty()) PostsStatus.Empty else PostsStatus.Success,
                                currentPage   = body.page,
                                totalPages    = body.pages,
                                isLoadingMore = false,
                            )
                        }
                    }
                } else {
                    _state.update {
                        it.copy(
                            status        = if (reset) PostsStatus.Error(tr("Server error. Please try again later.")) else it.status,
                            isLoadingMore = false,
                        )
                    }
                }
            }
            .onFailure { err ->
                _state.update {
                    it.copy(
                        status        = if (reset) PostsStatus.Error(userMessage(err, tr("Network error"))) else it.status,
                        isLoadingMore = false,
                    )
                }
            }
    }
}
