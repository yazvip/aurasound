package com.aurasound.app.data

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioStream as NpAudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException
import java.util.concurrent.TimeUnit

class OkHttpDownloader private constructor() : Downloader() {

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBody = dataToSend?.toRequestBody(null)
        val reqBuilder = okhttp3.Request.Builder()
            .method(httpMethod, requestBody)
            .url(url)
            .header("User-Agent", USER_AGENT)

        for ((headerName, headerValueList) in headers) {
            if (headerValueList.size > 1) {
                reqBuilder.removeHeader(headerName)
                for (value in headerValueList) {
                    reqBuilder.addHeader(headerName, value)
                }
            } else if (headerValueList.size == 1) {
                reqBuilder.header(headerName, headerValueList[0])
            }
        }

        val response = client.newCall(reqBuilder.build()).execute()
        if (response.code == 429) {
            response.close()
            throw ReCaptchaException("reCaptcha Challenge requested", url)
        }

        val responseBodyToReturn = response.body?.string()
        val latestUrl = response.request.url.toString()
        val responseHeaders = response.headers.toMultimap()

        return Response(
            response.code,
            response.message,
            responseHeaders,
            responseBodyToReturn,
            latestUrl
        )
    }

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

        val instance: OkHttpDownloader by lazy { OkHttpDownloader() }
    }
}

object NewPipeEngine {
    @Volatile
    private var initialized = false

    fun init() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            NewPipe.init(OkHttpDownloader.instance, Localization("id", "ID"))
            initialized = true
        }
    }

    fun resolveAudioStream(videoId: String): AudioStream {
        init()
        val url = if (videoId.startsWith("http")) videoId else "https://www.youtube.com/watch?v=$videoId"
        val streamInfo = StreamInfo.getInfo(ServiceList.YouTube, url)

        val audioStreams: List<NpAudioStream> = streamInfo.audioStreams
            .filter { !it.content.isNullOrBlank() && it.isUrl }

        // Prefer M4A (AAC) for universal Android ExoPlayer compatibility & low CPU, then Opus/WebM
        val bestAudio = audioStreams
            .sortedWith(
                compareByDescending<NpAudioStream> {
                    val mime = it.format?.mimeType.orEmpty()
                    when {
                        mime.contains("mp4", ignoreCase = true) -> 3
                        mime.contains("webm", ignoreCase = true) || mime.contains("opus", ignoreCase = true) -> 2
                        else -> 1
                    }
                }.thenByDescending { it.averageBitrate }
            )
            .firstOrNull()

        val selectedUrl: String
        val mimeType: String
        val bitrateBps: Long

        if (bestAudio != null) {
            selectedUrl = bestAudio.content
            mimeType = bestAudio.format?.mimeType ?: "audio/mp4"
            bitrateBps = (bestAudio.averageBitrate.coerceAtLeast(128)) * 1000L
        } else {
            // Fallback to progressive video+audio stream if audio-only list is empty
            val fallbackVideo = streamInfo.videoStreams
                .firstOrNull { !it.content.isNullOrBlank() && it.isUrl }
                ?: throw IllegalStateException("Tidak ada stream audio yang tersedia untuk lagu ini")
            selectedUrl = fallbackVideo.content
            mimeType = fallbackVideo.format?.mimeType ?: "video/mp4"
            bitrateBps = 128_000L
        }

        val bestThumb = streamInfo.thumbnails
            .maxByOrNull { it.height }?.url
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        return AudioStream(
            videoId = streamInfo.id.ifBlank { videoId },
            title = streamInfo.name.orEmpty(),
            artist = streamInfo.uploaderName.orEmpty(),
            thumbnailUrl = bestThumb,
            streamUrl = selectedUrl,
            proxyUrl = "", // Play NewPipe-resolved URL directly with ExoPlayer + OkHttp
            mimeType = mimeType,
            bitrate = bitrateBps,
            durationSec = streamInfo.duration.coerceAtLeast(0L),
            userAgent = OkHttpDownloader.USER_AGENT
        )
    }
}
