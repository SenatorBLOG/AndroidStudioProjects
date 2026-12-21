package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.tr
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.breatheonline.breathe.audio.MusicService
import com.breatheonline.breathe.data.models.MusicGenre
import com.breatheonline.breathe.data.models.MusicTrack
import com.breatheonline.breathe.data.repository.MusicRepository
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── State ─────────────────────────────────────────────────────────────────────

data class MusicUiState(
    val tracks:           List<MusicTrack> = emptyList(),
    val filteredTracks:   List<MusicTrack> = emptyList(),
    val isLoading:        Boolean          = false,
    val currentTrack:     MusicTrack?      = null,
    val isPlaying:        Boolean          = false,
    val isPreparing:      Boolean          = false,
    val currentPositionMs: Int             = 0,
    val durationMs:       Int              = 0,
    val selectedGenre: MusicGenre = MusicGenre.ALL,
    val searchQuery:      String           = "",
    val error:            String?          = null,
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class MusicViewModel @Inject constructor(
    private val repository: MusicRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(MusicUiState())
    val state: StateFlow<MusicUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller:       MediaController?  = null
    private var queue:            List<MusicTrack>  = emptyList()
    private var positionJob:      Job?              = null

    init {
        connect()
        loadTracks("meditation")
    }

    // ── Track loading ─────────────────────────────────────────────────────────

    fun loadTracks(tag: String = "meditation") {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.loadTracks(tag)
                .onSuccess { tracks ->
                    _state.update { s -> s.copy(tracks = tracks, isLoading = false) }
                    applyFilter(tracks)
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun selectGenre(genre: MusicGenre) {
        _state.update { it.copy(selectedGenre = genre) }
        loadTracks(if (genre == MusicGenre.ALL) "meditation" else genre.tag)
    }

    fun setSearchQuery(q: String) {
        _state.update { it.copy(searchQuery = q) }
        applyFilter()
    }

    private fun applyFilter(freshTracks: List<MusicTrack>? = null) {
        val st      = _state.value
        val source  = freshTracks ?: st.tracks
        val q       = st.searchQuery.lowercase()
        val filtered = if (q.isEmpty()) source
        else source.filter { t ->
            t.name.lowercase().contains(q) ||
            t.artistName.lowercase().contains(q) ||
            t.tags.any { it.lowercase().contains(q) }
        }
        _state.update { it.copy(filteredTracks = filtered) }
    }

    // ── Playback ──────────────────────────────────────────────────────────────

    /** Plays [track] and queues the visible list, so next/previous also work from the lock screen. */
    fun playTrack(track: MusicTrack) {
        val player = controller ?: return
        if (_state.value.currentTrack?.id == track.id) {
            togglePlayPause()
            return
        }
        queue = displayTracks().ifEmpty { listOf(track) }
        _state.update { it.copy(error = null) }
        player.setMediaItems(queue.map { it.toMediaItem() }, queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0), 0L)
        player.prepare()
        player.play()
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(posMs: Int) {
        controller?.seekTo(posMs.toLong())
        _state.update { it.copy(currentPositionMs = posMs) }
    }

    fun nextTrack()     { controller?.seekToNextMediaItem() }
    fun previousTrack() { controller?.seekToPreviousMediaItem() }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun displayTracks() =
        _state.value.filteredTracks.ifEmpty { _state.value.tracks }

    private fun connect() {
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            // Cancelled if the screen closed before the service answered
            val player = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = player
            player.repeatMode = Player.REPEAT_MODE_ALL
            player.addListener(object : Player.Listener {
                override fun onEvents(p: Player, events: Player.Events) = showPlayer(p)
                override fun onPlayerError(error: PlaybackException) =
                    _state.update { it.copy(error = tr("This track is unavailable. Try another one.")) }
            })
            showPlayer(player)
        }, ContextCompat.getMainExecutor(context))
    }

    private fun showPlayer(player: Player) {
        val item = player.currentMediaItem
        _state.update {
            it.copy(
                currentTrack      = item?.let { m -> queue.firstOrNull { t -> t.id == m.mediaId } ?: m.toTrack() },
                isPlaying         = player.isPlaying,
                isPreparing       = player.playbackState == Player.STATE_BUFFERING,
                currentPositionMs = player.currentPosition.toInt(),
                durationMs        = player.duration.takeIf { d -> d != C.TIME_UNSET }?.toInt() ?: 0,
            )
        }
        positionJob?.cancel()
        if (player.isPlaying) {
            positionJob = viewModelScope.launch {
                while (true) {
                    delay(1_000)
                    _state.update { it.copy(currentPositionMs = player.currentPosition.toInt()) }
                }
            }
        }
    }

    /** Leaves the service running, so music goes on after the app is closed. */
    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}

internal fun MusicTrack.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(audioUrl)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(artistName)
            .setArtworkUri(imageUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .build()
    )
    .build()

/** For a track that was already playing when the app was opened again. */
private fun MediaItem.toTrack() = MusicTrack(
    id         = mediaId,
    name       = mediaMetadata.title?.toString().orEmpty(),
    artistName = mediaMetadata.artist?.toString().orEmpty(),
    duration   = 0,
    audioUrl   = "",
    imageUrl   = mediaMetadata.artworkUri?.toString().orEmpty(),
    genre      = "",
    tags       = emptyList(),
)
