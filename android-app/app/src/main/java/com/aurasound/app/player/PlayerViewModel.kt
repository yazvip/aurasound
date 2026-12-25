package com.aurasound.app.player

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aurasound.app.data.GoEngineRepository
import com.aurasound.app.data.HomeFeed
import com.aurasound.app.data.Playlist
import com.aurasound.app.data.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val homeFeed: HomeFeed = HomeFeed(),
    val isLoadingHome: Boolean = false,
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Track> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val favorites: List<Track> = emptyList(),
    val history: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isResolvingStream: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingSec: Int? = null,
    val eqPresets: List<String> = emptyList(),
    val selectedEqPreset: Int = 0,
    val streamBitrateKbps: Int = 0,
    val streamCodec: String = "",
    val statusBanner: String? = null
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GoEngineRepository()

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null
    private var pendingMediaItem: MediaItem? = null
    private var lastDirectStreamUrl: String? = null
    private var lastTrackForFallback: Track? = null
    private var triedDirectFallback: Boolean = false
    private var sleepTimerJob: Job? = null
    private var resolveJob: Job? = null

    init {
        connectController()
        loadInitialData()
        startProgressTicker()
    }

    private fun connectController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _uiState.update {
                            it.copy(
                                isPlaying = isPlaying,
                                eqPresets = EqualizerHolder.getPresets()
                            )
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _uiState.update {
                            it.copy(
                                isBuffering = playbackState == Player.STATE_BUFFERING,
                                durationMs = ctrl.duration.coerceAtLeast(0L)
                            )
                        }
                        if (playbackState == Player.STATE_ENDED) {
                            playNext()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        // Automatic fallback: if local proxy URL failed, try direct stream URL once
                        val direct = lastDirectStreamUrl
                        val t = lastTrackForFallback
                        if (!triedDirectFallback && !direct.isNullOrBlank() && t != null) {
                            triedDirectFallback = true
                            val metadata = MediaMetadata.Builder()
                                .setTitle(t.title)
                                .setArtist(t.artist)
                                .setArtworkUri(Uri.parse(t.thumbnailUrl))
                                .build()
                            val item = MediaItem.Builder()
                                .setMediaId(t.id)
                                .setUri(direct)
                                .setMediaMetadata(metadata)
                                .build()
                            ctrl.setMediaItem(item)
                            ctrl.prepare()
                            ctrl.play()
                            return
                        }

                        val detail = error.cause?.message ?: error.errorCodeName
                        _uiState.update {
                            it.copy(
                                isPlaying = false,
                                isBuffering = false,
                                isResolvingStream = false,
                                statusBanner = "Gagal memutar audio ($detail)"
                            )
                        }
                    }
                })

                // If user tapped a track before controller finished connecting, start it now
                pendingMediaItem?.let { item ->
                    pendingMediaItem = null
                    ctrl.setMediaItem(item)
                    ctrl.prepare()
                    ctrl.play()
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(statusBanner = "Audio service error: ${e.message}") }
            }
        }, ctx.mainExecutor)
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                val ctrl = controller
                if (ctrl != null && ctrl.isPlaying) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.coerceAtLeast(0L)
                    _uiState.update {
                        if (it.positionMs != pos || it.durationMs != dur) {
                            it.copy(positionMs = pos, durationMs = dur)
                        } else it
                    }
                }
                delay(500)
            }
        }
    }

    fun loadInitialData() {
        viewModelScope.launch {
            val favs = repo.getFavorites()
            val hist = repo.getHistory()
            val pls = repo.getPlaylists()
            _uiState.update {
                it.copy(
                    favorites = favs,
                    history = hist,
                    playlists = pls,
                    eqPresets = EqualizerHolder.getPresets()
                )
            }
        }
        refreshHomeFeed()
    }

    fun refreshHomeFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHome = true, homeError = null) }
            repo.getHomeFeed()
                .onSuccess { feed ->
                    _uiState.update { it.copy(homeFeed = feed, isLoadingHome = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingHome = false,
                            homeError = err.message ?: "Gagal memuat feed"
                        )
                    }
                }
        }
    }

    fun updateSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun performSearch(query: String = _uiState.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            repo.searchTracks(trimmed)
                .onSuccess { tracks ->
                    _uiState.update { it.copy(searchResults = tracks, isSearching = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchError = err.message ?: "Pencarian gagal"
                        )
                    }
                }
        }
    }

    fun playTrack(track: Track, queueContext: List<Track>? = null) {
        val newQueue = queueContext?.takeIf { it.isNotEmpty() } ?: listOf(track)
        val idx = newQueue.indexOfFirst { it.id == track.id }.let { if (it >= 0) it else 0 }

        _uiState.update {
            it.copy(
                queue = newQueue,
                currentIndex = idx,
                currentTrack = track,
                isResolvingStream = true,
                statusBanner = null,
                positionMs = 0L,
                durationMs = track.durationSec * 1000L
            )
        }

        resolveAndStart(track)
    }

    fun handleSharedLink(text: String) {
        val id = extractVideoIdFromText(text)
        if (id.isBlank()) return
        val placeholder = Track(
            id = id,
            title = "Memuat Audio...",
            artist = "YouTube Audio",
            durationText = "--:--",
            durationSec = 0L,
            thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        )
        playTrack(placeholder, listOf(placeholder))
    }

    private fun extractVideoIdFromText(text: String): String {
        val regex = Regex("""(?:v=|youtu\.be/|shorts/|embed/)([A-Za-z0-9_-]{11})""")
        return regex.find(text)?.groupValues?.getOrNull(1) ?: ""
    }

    private fun resolveAndStart(track: Track) {
        resolveJob?.cancel()
        triedDirectFallback = false
        lastDirectStreamUrl = null
        lastTrackForFallback = track

        resolveJob = viewModelScope.launch {
            repo.resolveAudioStream(track.id)
                .onSuccess { stream ->
                    val resolvedTrack = track.copy(
                        title = stream.title.ifBlank { track.title },
                        artist = stream.artist.ifBlank { track.artist },
                        thumbnailUrl = stream.thumbnailUrl.ifBlank { track.thumbnailUrl },
                        durationSec = if (stream.durationSec > 0) stream.durationSec else track.durationSec
                    )
                    lastDirectStreamUrl = stream.streamUrl
                    lastTrackForFallback = resolvedTrack

                    // Prefer local loopback proxy (handles UA + Range headers cleanly), fallback to direct URL
                    val playbackUri = stream.proxyUrl.ifBlank { stream.streamUrl }

                    val metadata = MediaMetadata.Builder()
                        .setTitle(resolvedTrack.title)
                        .setArtist(resolvedTrack.artist)
                        .setArtworkUri(Uri.parse(resolvedTrack.thumbnailUrl))
                        .build()

                    val mediaItem = MediaItem.Builder()
                        .setMediaId(resolvedTrack.id)
                        .setUri(playbackUri)
                        .setMediaMetadata(metadata)
                        .build()

                    val ctrl = controller
                    if (ctrl != null) {
                        ctrl.setMediaItem(mediaItem)
                        ctrl.prepare()
                        ctrl.play()
                    } else {
                        pendingMediaItem = mediaItem
                    }

                    val codecLabel = when {
                        stream.mimeType.contains("audio/mp4") -> "AAC • M4A"
                        stream.mimeType.contains("opus") || stream.mimeType.contains("webm") -> "OPUS"
                        stream.mimeType.contains("video/mp4") -> "MP4 AUDIO"
                        else -> "AUDIO"
                    }

                    _uiState.update { state ->
                        val updatedQueue = state.queue.map { if (it.id == resolvedTrack.id) resolvedTrack else it }
                        state.copy(
                            currentTrack = resolvedTrack,
                            queue = updatedQueue,
                            isResolvingStream = false,
                            streamBitrateKbps = (stream.bitrate / 1000L).toInt(),
                            streamCodec = codecLabel
                        )
                    }

                    repo.addHistory(resolvedTrack)
                    val hist = repo.getHistory()
                    _uiState.update { it.copy(history = hist) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isResolvingStream = false,
                            statusBanner = "Gagal memuat audio: ${err.message}"
                        )
                    }
                }
        }
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            ctrl.play()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _uiState.update { it.copy(positionMs = positionMs) }
    }

    fun playNext() {
        val state = _uiState.value
        val q = state.queue
        if (q.isEmpty()) return

        val nextIdx = when {
            state.repeatMode == Player.REPEAT_MODE_ONE -> state.currentIndex
            state.shuffleEnabled && q.size > 1 -> (q.indices - state.currentIndex).random()
            state.currentIndex + 1 < q.size -> state.currentIndex + 1
            state.repeatMode == Player.REPEAT_MODE_ALL -> 0
            else -> return
        }

        val nextTrack = q[nextIdx]
        _uiState.update { it.copy(currentIndex = nextIdx, currentTrack = nextTrack, isResolvingStream = true) }
        resolveAndStart(nextTrack)
    }

    fun playPrevious() {
        val state = _uiState.value
        if (state.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val q = state.queue
        if (q.isEmpty()) return
        val prevIdx = if (state.currentIndex - 1 >= 0) state.currentIndex - 1 else q.lastIndex
        val prevTrack = q[prevIdx]
        _uiState.update { it.copy(currentIndex = prevIdx, currentTrack = prevTrack, isResolvingStream = true) }
        resolveAndStart(prevTrack)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _uiState.update { it.copy(repeatMode = next) }
    }

    fun addToQueue(track: Track) {
        _uiState.update { state ->
            if (state.queue.any { it.id == track.id }) state
            else state.copy(queue = state.queue + track, statusBanner = "Ditambahkan ke antrean")
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repo.toggleFavorite(track)
            val favs = repo.getFavorites()
            _uiState.update { it.copy(favorites = favs) }
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createPlaylist(name.trim())
            val pls = repo.getPlaylists()
            _uiState.update { it.copy(playlists = pls) }
        }
    }

    fun addToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repo.addToPlaylist(playlistId, track)
            val pls = repo.getPlaylists()
            _uiState.update { it.copy(playlists = pls, statusBanner = "Ditambahkan ke playlist") }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repo.deletePlaylist(playlistId)
            val pls = repo.getPlaylists()
            _uiState.update { it.copy(playlists = pls) }
        }
    }

    fun selectEqPreset(index: Int) {
        EqualizerHolder.usePreset(index)
        _uiState.update { it.copy(selectedEqPreset = index) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0) {
                _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
                delay(1000)
                remaining--
            }
            controller?.pause()
            _uiState.update { it.copy(sleepTimerRemainingSec = null, statusBanner = "Sleep timer selesai") }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    override fun onCleared() {
        controller?.release()
        controller = null
        super.onCleared()
    }
}
