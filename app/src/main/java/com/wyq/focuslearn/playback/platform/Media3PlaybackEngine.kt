package com.wyq.focuslearn.playback.platform

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.playback.domain.PlaybackController
import com.wyq.focuslearn.playback.domain.PlaybackPhase
import com.wyq.focuslearn.playback.domain.PlaybackRules
import com.wyq.focuslearn.playback.domain.PlaybackSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Media3PlaybackEngine(
    context: Context,
) : PlaybackController {
    private val player = ExoPlayer.Builder(context.applicationContext)
        .setSeekBackIncrementMs(PlaybackRules.SEEK_INCREMENT_MS)
        .setSeekForwardIncrementMs(PlaybackRules.SEEK_INCREMENT_MS)
        .setWakeMode(C.WAKE_MODE_NONE)
        .build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    private var lastError: PlaybackException? = null
    var isReleased = false
        private set
    private var ticker: Job? = null

    val media3Player: Player
        get() = player

    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updateSnapshot()
        }

        override fun onPlayerError(error: PlaybackException) {
            lastError = error
            updateSnapshot()
        }
    }

    init {
        player.addListener(listener)
        ticker = scope.launch {
            while (isActive) {
                updateSnapshot()
                delay(POSITION_SAMPLE_MS)
            }
        }
    }

    override fun prepare(
        media: PlayableMedia,
        startPositionMs: Long,
        playbackSpeed: Float,
        playWhenReady: Boolean,
    ) {
        check(!isReleased) { "播放器已经释放" }
        require(media.contentUri.startsWith("content://")) { "只允许播放 content URI" }
        lastError = null
        _snapshot.value = PlaybackSnapshot(
            phase = PlaybackPhase.PREPARING,
            positionMs = startPositionMs.coerceAtLeast(0L),
            durationMs = media.durationMs,
            playbackSpeed = PlaybackRules.requireAllowedSpeed(playbackSpeed),
        )
        player.setMediaItem(
            MediaItem.fromUri(Uri.parse(media.contentUri)),
            startPositionMs.coerceAtLeast(0L),
        )
        player.setPlaybackSpeed(playbackSpeed)
        player.playWhenReady = playWhenReady
        player.prepare()
    }

    override fun play() {
        if (!isReleased) player.play()
    }

    override fun pause() {
        if (!isReleased) player.pause()
    }

    override fun seekTo(positionMs: Long) {
        if (!isReleased) player.seekTo(positionMs.coerceAtLeast(0L))
    }

    override fun setPlaybackSpeed(speed: Float) {
        if (!isReleased) player.setPlaybackSpeed(PlaybackRules.requireAllowedSpeed(speed))
    }

    override fun retry() {
        if (isReleased) return
        lastError = null
        player.prepare()
        player.play()
    }

    override fun release() {
        if (isReleased) return
        isReleased = true
        ticker?.cancel()
        player.removeListener(listener)
        player.release()
        scope.cancel()
    }

    private fun updateSnapshot() {
        if (isReleased) return
        val durationMs = player.duration
            .takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _snapshot.value.durationMs
        val phase = when {
            lastError != null -> PlaybackPhase.ERROR
            player.playbackState == Player.STATE_BUFFERING -> PlaybackPhase.PREPARING
            player.playbackState == Player.STATE_READY -> PlaybackPhase.READY
            player.playbackState == Player.STATE_ENDED -> PlaybackPhase.ENDED
            else -> PlaybackPhase.IDLE
        }
        _snapshot.value = PlaybackSnapshot(
            phase = phase,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            playbackSpeed = PlaybackRules.normalizeStoredSpeed(player.playbackParameters.speed),
            error = lastError?.let { Media3ErrorMapper.map(it.errorCode) },
        )
    }

    private companion object {
        const val POSITION_SAMPLE_MS = 500L
    }
}
