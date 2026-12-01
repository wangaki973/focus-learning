package com.wyq.focuslearn.playback.data

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.playback.domain.PlaybackProgress
import java.nio.charset.StandardCharsets
import java.util.Base64

object PlaybackProgressCodec {
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(progress: PlaybackProgress): String {
        val encodedUri = encoder.encodeToString(
            progress.contentUri.toByteArray(StandardCharsets.UTF_8),
        )
        return listOf(
            progress.mediaId.value,
            encodedUri,
            progress.positionMs,
            progress.durationMs,
            progress.isCompleted,
            progress.updatedAtEpochMs,
        ).joinToString("|")
    }

    fun decode(rawValue: String): PlaybackProgress? = runCatching {
        val parts = rawValue.split('|')
        require(parts.size == FIELD_COUNT)
        PlaybackProgress(
            mediaId = MediaId(parts[0].toLong()),
            contentUri = String(decoder.decode(parts[1]), StandardCharsets.UTF_8),
            positionMs = parts[2].toLong(),
            durationMs = parts[3].toLong(),
            isCompleted = parts[4].toBooleanStrict(),
            updatedAtEpochMs = parts[5].toLong(),
        )
    }.getOrNull()

    private const val FIELD_COUNT = 6
}
