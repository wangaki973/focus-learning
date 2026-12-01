package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.MediaId

enum class PlaybackPhase {
    IDLE,
    PREPARING,
    READY,
    ENDED,
    ERROR,
}

enum class PlayerError {
    MEDIA_UNAVAILABLE,
    PERMISSION_REQUIRED,
    UNSUPPORTED_FORMAT,
    READ_FAILED,
}

data class PlaybackProgress(
    val mediaId: MediaId,
    val contentUri: String,
    val positionMs: Long,
    val durationMs: Long,
    val isCompleted: Boolean,
    val updatedAtEpochMs: Long,
) {
    init {
        require(contentUri.startsWith("content://")) { "播放进度必须使用 content URI" }
        require(positionMs >= 0L) { "播放位置不能为负数" }
        require(durationMs >= 0L) { "媒体时长不能为负数" }
        require(updatedAtEpochMs >= 0L) { "更新时间不能为负数" }
    }
}

data class PlaybackSnapshot(
    val phase: PlaybackPhase = PlaybackPhase.IDLE,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = PlaybackRules.DEFAULT_SPEED,
    val error: PlayerError? = null,
) {
    init {
        require(positionMs >= 0L) { "播放位置不能为负数" }
        require(durationMs >= 0L) { "媒体时长不能为负数" }
        require(PlaybackRules.isAllowedSpeed(playbackSpeed)) { "不支持的播放倍速" }
    }
}
