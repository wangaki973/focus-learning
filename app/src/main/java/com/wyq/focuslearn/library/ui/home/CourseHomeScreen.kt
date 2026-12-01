package com.wyq.focuslearn.library.ui.home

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.VideoAccessScope

@Composable
fun CourseHomeScreen(
    state: CourseHomeUiState,
    onManageAlbums: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onRefresh: () -> Unit,
    onIncreaseAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomeHeader(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                onManageAlbums = onManageAlbums,
            )
            if (state.accessScope == VideoAccessScope.PARTIAL) {
                HomePartialAccessBanner(onIncreaseAccess)
            }
            if (state.error != null && state.albums.isNotEmpty()) {
                HomeErrorBanner(onRefresh)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    state.isLoading -> HomeLoading()
                    state.albums.isEmpty() -> HomeEmpty(onManageAlbums)
                    else -> CourseList(state.albums, onOpenAlbum)
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onManageAlbums: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 10.dp, top = 24.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "专注学",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "今天想学哪一门？",
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            TextButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Text(if (isRefreshing) "刷新中" else "刷新")
            }
            TextButton(
                onClick = onManageAlbums,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Text("管理")
            }
        }
    }
}

@Composable
private fun HomePartialAccessBanner(onIncreaseAccess: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "当前只能访问部分视频",
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            TextButton(
                onClick = onIncreaseAccess,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("增加授权")
            }
        }
    }
}

@Composable
private fun CourseList(albums: List<LearningAlbum>, onOpenAlbum: (AlbumId) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "section_title") {
            Text(
                text = "我的课程",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        items(albums, key = { it.id.value }) { album ->
            CourseCard(album = album, onOpenAlbum = onOpenAlbum)
        }
    }
}

@Composable
private fun CourseCard(album: LearningAlbum, onOpenAlbum: (AlbumId) -> Unit) {
    val available = album.availability == AlbumAvailability.AVAILABLE &&
        album.accessibleVideoCount > 0
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 104.dp)
            .clickable(enabled = available) { onOpenAlbum(album.id) },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (available) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ) {
                Box(
                    modifier = Modifier.sizeIn(minWidth = 56.dp, minHeight = 56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = album.displayName.take(1),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (available) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = album.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = albumStatus(album),
                    color = if (available) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (available) {
                Text(
                    text = "进入",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private fun albumStatus(album: LearningAlbum): String = when (album.availability) {
    AlbumAvailability.AVAILABLE -> if (album.accessibleVideoCount > 0) {
        "${album.accessibleVideoCount} 个视频"
    } else {
        "暂无可访问视频"
    }
    AlbumAvailability.EMPTY -> "暂无可访问视频"
    AlbumAvailability.UNAVAILABLE -> "暂时无法访问"
}

@Composable
private fun HomeEmpty(onManageAlbums: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "还没有学习分类",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "从本地视频相册中，只选择你想专心学习的内容。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onManageAlbums,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("选择学习相册")
        }
    }
}

@Composable
private fun HomeLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text("正在整理课程")
    }
}

@Composable
private fun HomeErrorBanner(onRefresh: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "刷新失败，正在显示上次课程",
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = onRefresh, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                Text("重试")
            }
        }
    }
}
