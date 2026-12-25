package com.aurasound.app.data

import auracore.Auracore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoEngineRepository {

    suspend fun getHomeFeed(): Result<HomeFeed> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Auracore.getHomeFeed()
            HomeFeed.fromJson(raw)
        }
    }

    suspend fun searchTracks(query: String): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Auracore.searchTracks(query)
            Track.listFromJson(raw)
        }
    }

    /**
     * Primary: NewPipeExtractor (decrypts signatures & handles YouTube n-param to avoid HTTP 403).
     * Fallback: Go local InnerTube resolver.
     */
    suspend fun resolveAudioStream(videoId: String): Result<AudioStream> = withContext(Dispatchers.IO) {
        val npResult = runCatching { NewPipeEngine.resolveAudioStream(videoId) }
        if (npResult.isSuccess && npResult.getOrNull()?.streamUrl?.isNotBlank() == true) {
            return@withContext npResult
        }

        // Fallback to Go Core Engine if NewPipeExtractor encounters an unexpected error
        val goResult = runCatching {
            val raw = Auracore.resolveAudioStream(videoId)
            AudioStream.fromJson(raw)
        }
        if (goResult.isSuccess && goResult.getOrNull()?.streamUrl?.isNotBlank() == true) {
            return@withContext goResult
        }

        // Surface the primary NewPipeExtractor error clearly
        Result.failure(npResult.exceptionOrNull() ?: goResult.exceptionOrNull() ?: IllegalStateException("Gagal memuat stream audio"))
    }

    suspend fun getFavorites(): List<Track> = withContext(Dispatchers.IO) {
        runCatching { Track.listFromJson(Auracore.getFavorites()) }.getOrDefault(emptyList())
    }

    suspend fun toggleFavorite(track: Track): Boolean = withContext(Dispatchers.IO) {
        runCatching { Auracore.toggleFavorite(track.toJson()) }.getOrDefault(false)
    }

    suspend fun getHistory(): List<Track> = withContext(Dispatchers.IO) {
        runCatching { Track.listFromJson(Auracore.getHistory()) }.getOrDefault(emptyList())
    }

    suspend fun addHistory(track: Track) = withContext(Dispatchers.IO) {
        runCatching { Auracore.addHistory(track.toJson()) }
    }

    suspend fun getPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        runCatching { Playlist.listFromJson(Auracore.getPlaylists()) }.getOrDefault(emptyList())
    }

    suspend fun createPlaylist(name: String): Result<Playlist> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Auracore.createPlaylist(name)
            Playlist.fromJson(org.json.JSONObject(raw))
        }
    }

    suspend fun addToPlaylist(playlistId: String, track: Track) = withContext(Dispatchers.IO) {
        runCatching { Auracore.addToPlaylist(playlistId, track.toJson()) }
    }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        runCatching { Auracore.deletePlaylist(playlistId) }
    }
}
