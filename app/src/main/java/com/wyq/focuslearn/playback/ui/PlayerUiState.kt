package com.wyq.focuslearn.playback.ui

import com.wyq.focuslearn.playback.domain.PlaybackPhase
import com.wyq.focuslearn.playback.domain.PlaybackRules
import com.wyq.focuslearn.playback.domain.PlayerError

data class PlayerUiState(
    val title: String,
    val phase: PlaybackPhase = PlaybackPhase.IDLE,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = PlaybackRules.DEFAULT_SPEED,
    val isDragging: Boolean = false,
    val controlsVisible: Boolean = true,
    val isFullscreen: Boolean = false,
    val error: PlayerError? = null,
) {
    val isPreparing: Boolean
        get() = phase == PlaybackPhase.IDLE || phase == PlaybackPhase.PREPARING

    val hasEnded: Boolean
        get() = phase == PlaybackPhase.ENDED
}

sealed interface PlayerEvent {
    data object NavigateBack : PlayerEvent
    data object RestoreVideoPermission : PlayerEvent
}
