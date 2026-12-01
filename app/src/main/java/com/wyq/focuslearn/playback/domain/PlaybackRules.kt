package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.PlayableMedia
import kotlin.math.max

object PlaybackRules {
    val ALLOWED_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    const val DEFAULT_SPEED = 1.0f
    const val SEEK_INCREMENT_MS = 10_000L
    private const val MIN_STARTED_POSITION_MS = 5_000L
    private const val COMPLETION_REMAINING_MS = 30_000L
    private const val COMPLETION_RATIO = 0.95

    fun restorePosition(
        media: PlayableMedia,
        progress: PlaybackProgress?,
    ): Long {
        if (progress == null) return 0L
        if (progress.mediaId != media.mediaId) return 0L
        if (progress.contentUri != media.contentUri) return 0L
        if (progress.isCompleted || progress.positionMs < MIN_STARTED_POSITION_MS) return 0L

        val knownDuration = media.durationMs.takeIf { it > 0L } ?: progress.durationMs
        return if (knownDuration > 0L) {
            progress.positionMs.coerceIn(0L, knownDuration)
        } else {
            progress.positionMs
        }
    }

    fun isCompleted(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0L || positionMs < MIN_STARTED_POSITION_MS) return false
        val safePosition = positionMs.coerceAtMost(durationMs)
        val reachedRatio = safePosition.toDouble() / durationMs.toDouble() >= COMPLETION_RATIO
        val reachedEndingWindow = durationMs > COMPLETION_REMAINING_MS &&
            durationMs - safePosition <= COMPLETION_REMAINING_MS
        return reachedRatio || reachedEndingWindow
    }

    fun seekPosition(
        currentPositionMs: Long,
        deltaMs: Long,
        durationMs: Long,
    ): Long {
        val target = max(0L, currentPositionMs + deltaMs)
        return if (durationMs > 0L) target.coerceAtMost(durationMs) else target
    }

    fun isAllowedSpeed(speed: Float): Boolean = speed in ALLOWED_SPEEDS

    fun normalizeStoredSpeed(speed: Float): Float =
        if (isAllowedSpeed(speed)) speed else DEFAULT_SPEED

    fun requireAllowedSpeed(speed: Float): Float {
        require(isAllowedSpeed(speed)) { "不支持的播放倍速：$speed" }
        return speed
    }
}
