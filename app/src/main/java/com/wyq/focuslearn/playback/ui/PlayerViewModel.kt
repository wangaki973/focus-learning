package com.wyq.focuslearn.playback.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.playback.domain.PlaybackController
import com.wyq.focuslearn.playback.domain.PlaybackProgressRepository
import com.wyq.focuslearn.playback.domain.PlaybackProgressCoordinator
import com.wyq.focuslearn.playback.domain.PlaybackPhase
import com.wyq.focuslearn.playback.domain.PlaybackRules
import com.wyq.focuslearn.playback.domain.PlaybackSnapshot
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val media: PlayableMedia,
    private val controller: PlaybackController,
    private val progressRepository: PlaybackProgressRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(
        PlayerUiState(
            title = media.displayName,
            durationMs = media.durationMs,
        ),
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val eventsChannel = Channel<PlayerEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()
    private val progressCoordinator = PlaybackProgressCoordinator(progressRepository)
    private var latestSnapshot = PlaybackSnapshot(durationMs = media.durationMs)

    init {
        viewModelScope.launch {
            val progress = progressRepository.observeProgress(media.mediaId).first()
            progressCoordinator.seed(progress)
            val speed = PlaybackRules.normalizeStoredSpeed(
                progressRepository.observeDefaultSpeed().first(),
            )
            controller.prepare(
                media = media,
                startPositionMs = PlaybackRules.restorePosition(media, progress),
                playbackSpeed = speed,
                playWhenReady = true,
            )
        }
        viewModelScope.launch {
            controller.snapshot.collect { snapshot ->
                latestSnapshot = snapshot
                val current = _state.value
                _state.value = current.copy(
                    phase = snapshot.phase,
                    isPlaying = snapshot.isPlaying,
                    positionMs = if (current.isDragging) current.positionMs else snapshot.positionMs,
                    durationMs = snapshot.durationMs.takeIf { it > 0L } ?: media.durationMs,
                    playbackSpeed = snapshot.playbackSpeed,
                    error = snapshot.error,
                )
                if (snapshot.phase == PlaybackPhase.READY || snapshot.phase == PlaybackPhase.ENDED) {
                    progressCoordinator.save(
                        media = media,
                        snapshot = snapshot,
                        force = snapshot.phase == PlaybackPhase.ENDED,
                    )
                }
            }
        }
    }

    fun play() = controller.play()

    fun pause() {
        controller.pause()
        saveCurrent(force = true)
    }

    fun togglePlayback() {
        if (_state.value.isPlaying) pause() else play()
    }

    fun seekBack() = seekBy(-PlaybackRules.SEEK_INCREMENT_MS)

    fun seekForward() = seekBy(PlaybackRules.SEEK_INCREMENT_MS)

    fun onSeekStarted() {
        _state.value = _state.value.copy(isDragging = true)
    }

    fun onSeekChanged(positionMs: Long) {
        if (!_state.value.isDragging) return
        _state.value = _state.value.copy(
            positionMs = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L)),
        )
    }

    fun onSeekFinished() {
        val current = _state.value
        if (!current.isDragging) return
        controller.seekTo(current.positionMs)
        _state.value = current.copy(isDragging = false)
        saveCurrent(force = true)
    }

    fun setPlaybackSpeed(speed: Float) {
        if (!PlaybackRules.isAllowedSpeed(speed)) return
        controller.setPlaybackSpeed(speed)
        _state.value = _state.value.copy(playbackSpeed = speed)
        viewModelScope.launch { progressRepository.saveDefaultSpeed(speed) }
    }

    fun replay() {
        controller.seekTo(0L)
        controller.play()
    }

    fun retry() = controller.retry()

    fun toggleControls() {
        _state.value = _state.value.copy(controlsVisible = !_state.value.controlsVisible)
    }

    fun setControlsVisible(visible: Boolean) {
        _state.value = _state.value.copy(controlsVisible = visible)
    }

    fun setFullscreen(fullscreen: Boolean) {
        _state.value = _state.value.copy(isFullscreen = fullscreen)
    }

    fun onBack() {
        viewModelScope.launch {
            progressCoordinator.save(media, currentSnapshot(), force = true)
            eventsChannel.send(PlayerEvent.NavigateBack)
        }
    }

    fun onSystemBack() {
        if (_state.value.isFullscreen) {
            setFullscreen(false)
        } else {
            onBack()
        }
    }

    fun onBackground() {
        controller.pause()
        saveCurrent(force = true)
    }

    fun restorePermission() {
        controller.pause()
        saveCurrent(force = true)
        viewModelScope.launch { eventsChannel.send(PlayerEvent.RestoreVideoPermission) }
    }

    private fun seekBy(deltaMs: Long) {
        val current = _state.value
        controller.seekTo(
            PlaybackRules.seekPosition(
                currentPositionMs = current.positionMs,
                deltaMs = deltaMs,
                durationMs = current.durationMs,
            ),
        )
    }

    private fun saveCurrent(force: Boolean) {
        viewModelScope.launch {
            progressCoordinator.save(media, currentSnapshot(), force)
        }
    }

    private fun currentSnapshot(): PlaybackSnapshot {
        val state = _state.value
        return latestSnapshot.copy(
            phase = state.phase,
            isPlaying = state.isPlaying,
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            playbackSpeed = state.playbackSpeed,
            error = state.error,
        )
    }

    companion object {
        fun factory(
            media: PlayableMedia,
            controller: PlaybackController,
            progressRepository: PlaybackProgressRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(PlayerViewModel::class.java))
                return PlayerViewModel(media, controller, progressRepository) as T
            }
        }
    }
}
