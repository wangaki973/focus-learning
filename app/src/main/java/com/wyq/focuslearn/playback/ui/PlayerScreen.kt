package com.wyq.focuslearn.playback.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.playback.domain.PlayerError

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onTogglePlayback: () -> Unit,
    onReplay: () -> Unit,
    onToggleControls: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekStarted: () -> Unit,
    onSeekChanged: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onRetry: () -> Unit,
    onRestorePermission: () -> Unit,
    videoSurface: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onToggleControls),
        ) {
            videoSurface()
        }

        if (state.isPreparing) {
            PlayerLoading(modifier = Modifier.align(Alignment.Center))
        }

        if (state.hasEnded) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("本节课程已播放完成", color = Color.White)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onReplay,
                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                ) {
                    Text("重新播放")
                }
            }
        }

        state.error?.let { error ->
            PlayerErrorContent(
                error = error,
                onBack = onBack,
                onRetry = onRetry,
                onRestorePermission = onRestorePermission,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (state.controlsVisible && state.error == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                PlayerTopBar(
                    title = state.title,
                    isFullscreen = state.isFullscreen,
                    onBack = onBack,
                    onToggleFullscreen = onToggleFullscreen,
                )
                PlayerControls(
                    state = state,
                    onTogglePlayback = onTogglePlayback,
                    onSeekBack = onSeekBack,
                    onSeekForward = onSeekForward,
                    onSeekStarted = onSeekStarted,
                    onSeekChanged = onSeekChanged,
                    onSeekFinished = onSeekFinished,
                    onSetSpeed = onSetSpeed,
                    modifier = Modifier.padding(bottom = 32.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerErrorContent(
    error: PlayerError,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRestorePermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = when (error) {
        PlayerError.MEDIA_UNAVAILABLE -> PlayerErrorCopy(
            title = "视频已不可用",
            description = "视频可能已被移动或删除。返回课程列表刷新后再试。",
            actionLabel = "返回课程列表",
            onAction = onBack,
        )
        PlayerError.PERMISSION_REQUIRED -> PlayerErrorCopy(
            title = "视频权限已失效",
            description = "恢复视频访问权限后，可以继续学习。",
            actionLabel = "恢复视频权限",
            onAction = onRestorePermission,
        )
        PlayerError.UNSUPPORTED_FORMAT -> PlayerErrorCopy(
            title = "暂不支持这个视频格式",
            description = "当前设备无法解码这段视频，其他课程不受影响。",
            actionLabel = "返回课程列表",
            onAction = onBack,
        )
        PlayerError.READ_FAILED -> PlayerErrorCopy(
            title = "读取视频失败",
            description = "本地视频暂时无法读取，可以重试当前课程。",
            actionLabel = "重试",
            onAction = onRetry,
        )
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = copy.title,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = copy.description,
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = copy.onAction,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(copy.actionLabel)
        }
    }
}

private data class PlayerErrorCopy(
    val title: String,
    val description: String,
    val actionLabel: String,
    val onAction: () -> Unit,
)

@Composable
private fun PlayerTopBar(
    title: String,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            Text("返回", color = Color.White)
        }
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .semantics { contentDescription = "课程标题：$title" },
        )
        TextButton(
            onClick = onToggleFullscreen,
            modifier = Modifier.sizeIn(minWidth = 56.dp, minHeight = 48.dp),
        ) {
            Text(if (isFullscreen) "退出全屏" else "全屏", color = Color.White)
        }
    }
}

@Composable
private fun PlayerLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primaryContainer)
        Spacer(Modifier.height(12.dp))
        Text("正在准备视频", color = Color.White)
    }
}
