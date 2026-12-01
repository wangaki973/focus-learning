package com.wyq.focuslearn.library.ui.videos

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.MediaId
import java.util.Locale

@Composable
fun VideoListScreen(
    state: VideoListUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenVideo: (MediaId) -> Unit,
    modifier: Modifier = Modifier,
    loadThumbnail: suspend (MediaId, Int, Int) -> Bitmap? = { _, _, _ -> null },
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            VideoListHeader(
                albumName = state.albumName,
                isRefreshing = state.isRefreshing,
                onBack = onBack,
                onRefresh = onRefresh,
            )
            if (state.error != null && state.videos.isNotEmpty()) {
                VideoListErrorBanner(onRefresh)
            }
            if (state.mediaUnavailable) {
                MediaUnavailableBanner(onRefresh)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.isLoading -> VideoListLoading()
                    state.error != null && state.videos.isEmpty() -> VideoListFailure(onRefresh)
                    state.videos.isEmpty() -> VideoListEmpty(onRefresh)
                    else -> VideoItems(
                        videos = state.videos,
                        onOpenVideo = onOpenVideo,
                        loadThumbnail = loadThumbnail,
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoListHeader(
    albumName: String,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            Text("返回")
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        ) {
            Text(
                text = albumName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "选择一节课程开始学习",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            Text(if (isRefreshing) "刷新中" else "刷新")
        }
    }
}

@Composable
private fun VideoItems(
    videos: List<LearningVideo>,
    onOpenVideo: (MediaId) -> Unit,
    loadThumbnail: suspend (MediaId, Int, Int) -> Bitmap?,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(videos, key = { it.id.value }) { video ->
            VideoRow(
                video = video,
                onClick = { onOpenVideo(video.id) },
                loadThumbnail = loadThumbnail,
            )
        }
    }
}

@Composable
private fun VideoRow(
    video: LearningVideo,
    onClick: () -> Unit,
    loadThumbnail: suspend (MediaId, Int, Int) -> Bitmap?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 96.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "视频：${video.displayName}"
            }
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VideoThumbnail(
                mediaId = video.id,
                displayName = video.displayName,
                loadThumbnail = loadThumbnail,
                modifier = Modifier.size(width = 112.dp, height = 72.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 6.dp),
            ) {
                Text(
                    text = video.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "${formatDuration(video.durationMs)} · ${formatSize(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(Locale.US, hours, minutes, seconds)
    } else {
        "%02d:%02d".format(Locale.US, minutes, seconds)
    }
}

internal fun formatSize(sizeBytes: Long): String {
    val megabytes = sizeBytes.toDouble() / (1024.0 * 1024.0)
    return if (megabytes >= 1.0) {
        "%.1f MB".format(Locale.US, megabytes)
    } else {
        "%.0f KB".format(Locale.US, sizeBytes.toDouble() / 1024.0)
    }
}

@Composable
private fun VideoListLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text("正在读取课程视频")
    }
}

@Composable
private fun VideoListEmpty(onRefresh: () -> Unit) {
    VideoListMessage(
        title = "这个分类暂时没有可访问视频",
        description = "如果刚移动或下载了视频，可以刷新后再看。",
        buttonLabel = "刷新",
        onAction = onRefresh,
    )
}

@Composable
private fun VideoListFailure(onRefresh: () -> Unit) {
    VideoListMessage(
        title = "暂时无法读取课程视频",
        description = "请检查视频权限后重试，已保存的课程分类不会被删除。",
        buttonLabel = "重试",
        onAction = onRefresh,
    )
}

@Composable
private fun VideoListMessage(
    title: String,
    description: String,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(30.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onAction,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(buttonLabel)
        }
    }
}

@Composable
private fun VideoListErrorBanner(onRefresh: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "刷新失败，正在显示上次结果",
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = onRefresh, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                Text("重试")
            }
        }
    }
}

@Composable
private fun MediaUnavailableBanner(onRefresh: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "这个视频已移动、删除或暂时无法访问",
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = onRefresh, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                Text("刷新")
            }
        }
    }
}
