package com.wyq.focuslearn.playback.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.playback.domain.PlaybackProgressRepository
import com.wyq.focuslearn.playback.platform.FullscreenController
import com.wyq.focuslearn.playback.platform.Media3VideoSurface
import com.wyq.focuslearn.playback.platform.PlaybackSessionOwnerViewModel
import kotlinx.coroutines.delay

@Composable
fun PlayerRoute(
    media: PlayableMedia,
    progressRepository: PlaybackProgressRepository,
    onBack: () -> Unit,
    onRestorePermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val fullscreenController = remember(activity) { FullscreenController(activity) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val sessionOwner: PlaybackSessionOwnerViewModel = viewModel()
    val playerViewModel: PlayerViewModel = viewModel(
        factory = PlayerViewModel.factory(media, sessionOwner.controller, progressRepository),
    )
    val state by playerViewModel.state.collectAsStateWithLifecycle()
    val accessibilityManager = remember(context) {
        context.getSystemService(AccessibilityManager::class.java)
    }

    LaunchedEffect(playerViewModel) {
        playerViewModel.events.collect { event ->
            when (event) {
                PlayerEvent.NavigateBack -> onBack()
                PlayerEvent.RestoreVideoPermission -> onRestorePermission()
            }
        }
    }

    LaunchedEffect(state.isFullscreen) {
        fullscreenController.setFullscreen(state.isFullscreen)
    }

    LaunchedEffect(state.isPlaying, state.controlsVisible) {
        if (
            state.isPlaying &&
            state.controlsVisible &&
            accessibilityManager?.isTouchExplorationEnabled != true
        ) {
            delay(CONTROLS_HIDE_DELAY_MS)
            playerViewModel.setControlsVisible(false)
        }
    }

    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !activity.isChangingConfigurations) {
                playerViewModel.onBackground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            fullscreenController.restore()
        }
    }

    BackHandler { playerViewModel.onSystemBack() }

    PlayerScreen(
        state = state,
        onBack = playerViewModel::onSystemBack,
        onTogglePlayback = playerViewModel::togglePlayback,
        onReplay = playerViewModel::replay,
        onToggleControls = playerViewModel::toggleControls,
        onSeekBack = playerViewModel::seekBack,
        onSeekForward = playerViewModel::seekForward,
        onSeekStarted = playerViewModel::onSeekStarted,
        onSeekChanged = playerViewModel::onSeekChanged,
        onSeekFinished = playerViewModel::onSeekFinished,
        onSetSpeed = playerViewModel::setPlaybackSpeed,
        onToggleFullscreen = { playerViewModel.setFullscreen(!state.isFullscreen) },
        onRetry = playerViewModel::retry,
        onRestorePermission = playerViewModel::restorePermission,
        videoSurface = {
            Media3VideoSurface(
                player = sessionOwner.engine.media3Player,
                modifier = Modifier.fillMaxSize(),
            )
        },
        modifier = modifier,
    )
}

private tailrec fun Context.findActivity(): Activity = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("播放器必须运行在 Activity 中")
}

private const val CONTROLS_HIDE_DELAY_MS = 3_000L
