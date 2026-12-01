package com.wyq.focuslearn.playback.ui

import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.playback.domain.PlaybackController
import com.wyq.focuslearn.playback.domain.PlaybackSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakePlaybackController : PlaybackController {
    override val snapshot: StateFlow<PlaybackSnapshot> = MutableStateFlow(PlaybackSnapshot())
    var preparedMedia: PlayableMedia? = null
    var preparedPositionMs: Long? = null
    var preparedSpeed: Float? = null
    var preparedPlayWhenReady: Boolean? = null
    var playCount = 0
    var pauseCount = 0
    var retryCount = 0
    var releaseCount = 0
    val seekPositions = mutableListOf<Long>()
    val speeds = mutableListOf<Float>()

    override fun prepare(
        media: PlayableMedia,
        startPositionMs: Long,
        playbackSpeed: Float,
        playWhenReady: Boolean,
    ) {
        preparedMedia = media
        preparedPositionMs = startPositionMs
        preparedSpeed = playbackSpeed
        preparedPlayWhenReady = playWhenReady
    }

    override fun play() {
        playCount += 1
    }

    override fun pause() {
        pauseCount += 1
    }

    override fun seekTo(positionMs: Long) {
        seekPositions += positionMs
    }

    override fun setPlaybackSpeed(speed: Float) {
        speeds += speed
    }

    override fun retry() {
        retryCount += 1
    }

    override fun release() {
        releaseCount += 1
    }
}
