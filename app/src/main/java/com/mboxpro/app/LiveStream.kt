package com.mboxpro.app

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import java.net.HttpURLConnection
import java.net.URL

/* ============================================================================
   Live TV streams (IPTV): many send H.264 without "IDR" keyframes, or a master
   playlist that declares only an audio codec. ExoPlayer then plays sound but no
   picture. These settings make it find the video anyway.
   ============================================================================ */
@OptIn(UnstableApi::class)
internal class LiveFriendlyMediaSourceFactory(dataSourceFactory: DataSource.Factory) : MediaSource.Factory {
    private val tsFlags = DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
        DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS

    private val hls = HlsMediaSource.Factory(dataSourceFactory)
        .setExtractorFactory(DefaultHlsExtractorFactory(tsFlags, true))
        .setAllowChunklessPreparation(false)

    private val other = DefaultMediaSourceFactory(
        dataSourceFactory,
        DefaultExtractorsFactory()
            .setTsExtractorFlags(tsFlags)
            .setConstantBitrateSeekingEnabled(true)
    )

    override fun setDrmSessionManagerProvider(p: DrmSessionManagerProvider): MediaSource.Factory {
        hls.setDrmSessionManagerProvider(p); other.setDrmSessionManagerProvider(p); return this
    }

    override fun setLoadErrorHandlingPolicy(p: LoadErrorHandlingPolicy): MediaSource.Factory {
        hls.setLoadErrorHandlingPolicy(p); other.setLoadErrorHandlingPolicy(p); return this
    }

    override fun getSupportedTypes(): IntArray = intArrayOf(C.CONTENT_TYPE_HLS, C.CONTENT_TYPE_DASH, C.CONTENT_TYPE_OTHER)

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val isHls = mediaItem.localConfiguration?.mimeType == MimeTypes.APPLICATION_M3U8 ||
            mediaItem.localConfiguration?.uri?.toString()?.substringBefore("?")?.lowercase()?.endsWith(".m3u8") == true
        return if (isHls) hls.createMediaSource(mediaItem) else other.createMediaSource(mediaItem)
    }
}

internal object LiveStreamFix {
    fun hasVideo(tracks: Tracks): Boolean = tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }
    fun hasAudio(tracks: Tracks): Boolean = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO }

    /** For an HLS master playlist return the first variant (media playlist) URL; null if it isn't a master. */
    fun firstVariant(masterUrl: String, headers: Map<String, String>): String? = try {
        val conn = (URL(masterUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 10000
            setRequestProperty("User-Agent", PLAYER_UA)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        if (!text.contains("#EXT-X-STREAM-INF")) null
        else {
            val lines = text.lines().map { it.trim() }
            // highest-listed variant after a STREAM-INF line
            val idx = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF") }
            lines.drop(idx + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }?.let { URL(URL(masterUrl), it).toString() }
        }
    } catch (_: Exception) {
        null
    }
}
