package com.aurasound.app.data

import org.json.JSONArray
import org.json.JSONObject

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationText: String,
    val durationSec: Long,
    val thumbnailUrl: String,
    val isLocal: Boolean = false,
    val localUri: String = ""
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("artist", artist)
        put("durationText", durationText)
        put("durationSec", durationSec)
        put("thumbnailUrl", thumbnailUrl)
        put("isLocal", isLocal)
        put("localUri", localUri)
    }.toString()

    companion object {
        fun fromJson(obj: JSONObject): Track = Track(
            id = obj.optString("id"),
            title = obj.optString("title"),
            artist = obj.optString("artist"),
            durationText = obj.optString("durationText", "0:00"),
            durationSec = obj.optLong("durationSec", 0L),
            thumbnailUrl = obj.optString("thumbnailUrl"),
            isLocal = obj.optBoolean("isLocal", false),
            localUri = obj.optString("localUri", "")
        )

        fun listFromJson(raw: String): List<Track> {
            val arr = JSONArray(raw)
            return List(arr.length()) { idx -> fromJson(arr.getJSONObject(idx)) }
        }
    }
}

data class AudioStream(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val streamUrl: String,
    val proxyUrl: String,
    val mimeType: String,
    val bitrate: Long,
    val durationSec: Long,
    val userAgent: String
) {
    companion object {
        fun fromJson(raw: String): AudioStream {
            val obj = JSONObject(raw)
            return AudioStream(
                videoId = obj.optString("videoId"),
                title = obj.optString("title"),
                artist = obj.optString("artist"),
                thumbnailUrl = obj.optString("thumbnailUrl"),
                streamUrl = obj.optString("streamUrl"),
                proxyUrl = obj.optString("proxyUrl"),
                mimeType = obj.optString("mimeType"),
                bitrate = obj.optLong("bitrate", 0L),
                durationSec = obj.optLong("durationSec", 0L),
                userAgent = obj.optString("userAgent")
            )
        }
    }
}

data class Playlist(
    val id: String,
    val name: String,
    val createdAt: Long,
    val tracks: List<Track>
) {
    companion object {
        fun fromJson(obj: JSONObject): Playlist {
            val arr = obj.optJSONArray("tracks") ?: JSONArray()
            val tracks = List(arr.length()) { i -> Track.fromJson(arr.getJSONObject(i)) }
            return Playlist(
                id = obj.optString("id"),
                name = obj.optString("name"),
                createdAt = obj.optLong("createdAt", 0L),
                tracks = tracks
            )
        }

        fun listFromJson(raw: String): List<Playlist> {
            val arr = JSONArray(raw)
            return List(arr.length()) { i -> fromJson(arr.getJSONObject(i)) }
        }
    }
}

data class HomeFeed(
    val featured: List<Track> = emptyList(),
    val chill: List<Track> = emptyList(),
    val trending: List<Track> = emptyList()
) {
    companion object {
        fun fromJson(raw: String): HomeFeed {
            val obj = JSONObject(raw)
            fun parseArr(key: String): List<Track> {
                val arr = obj.optJSONArray(key) ?: return emptyList()
                return List(arr.length()) { i -> Track.fromJson(arr.getJSONObject(i)) }
            }
            return HomeFeed(
                featured = parseArr("featured"),
                chill = parseArr("chill"),
                trending = parseArr("trending")
            )
        }
    }
}
