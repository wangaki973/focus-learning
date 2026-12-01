package com.wyq.focuslearn.playback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun PlayerControls(
    state: PlayerUiState,
    onTogglePlayback: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekStarted: () -> Unit,
    onSeekChanged: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Slider(
            value = state.positionMs
                .coerceIn(0L, state.durationMs.coerceAtLeast(0L))
                .toFloat(),
            onValueChange = { value ->
                if (!state.isDragging) onSeekStarted()
                onSeekChanged(value.toLong())
            },
            onValueChangeFinished = onSeekFinished,
            valueRange = 0f..state.durationMs.coerceAtLeast(1L).toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .semantics { contentDescription = "播放进度" },
        )
        Text(
            text = "${formatPlaybackTime(state.positionMs)} / ${formatPlaybackTime(state.durationMs)}",
            modifier = Modifier.padding(bottom = 8.dp),
            color = androidx.compose.ui.graphics.Color.White,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onSeekBack,
                modifier = Modifier.sizeIn(minWidth = 56.dp, minHeight = 48.dp),
            ) {
                Text("−10 秒")
            }
            val playbackLabel = if (state.isPlaying) "暂停" else "播放"
            Button(
                onClick = onTogglePlayback,
                modifier = Modifier
                    .sizeIn(minWidth = 72.dp, minHeight = 52.dp)
                    .semantics { contentDescription = playbackLabel },
            ) {
                Text(playbackLabel)
            }
            TextButton(
                onClick = onSeekForward,
                modifier = Modifier.sizeIn(minWidth = 56.dp, minHeight = 48.dp),
            ) {
                Text("+10 秒")
            }
        }
        PlaybackSpeedSelector(
            selectedSpeed = state.playbackSpeed,
            onSpeedSelected = onSetSpeed,
        )
    }
}

internal fun formatSpeed(speed: Float): String = when (speed) {
    1.0f, 2.0f -> speed.toInt().toString()
    else -> speed.toString()
}

internal fun formatPlaybackTime(timeMs: Long): String {
    val totalSeconds = timeMs.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(java.util.Locale.US, hours, minutes, seconds)
    } else {
        "%02d:%02d".format(java.util.Locale.US, minutes, seconds)
    }
}
