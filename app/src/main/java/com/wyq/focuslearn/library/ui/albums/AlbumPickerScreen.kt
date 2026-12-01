package com.wyq.focuslearn.library.ui.albums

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.VideoAccessScope

@Composable
fun AlbumPickerScreen(
    state: AlbumPickerUiState,
    onToggleAlbum: (com.wyq.focuslearn.library.domain.AlbumId) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSave: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onIncreaseAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AlbumPickerHeader(onBack = onBack, onRefresh = onRefresh, isRefreshing = state.isRefreshing)

            if (state.accessScope == VideoAccessScope.PARTIAL) {
                PartialAccessBanner(onIncreaseAccess)
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                label = { Text("搜索视频相册") },
                singleLine = true,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AlbumPickerContent(
                    state = state,
                    onToggleAlbum = onToggleAlbum,
                    onRefresh = onRefresh,
                )
            }

            Button(
                onClick = onSave,
                enabled = !state.isLoading && !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .height(52.dp),
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.sizeIn(maxWidth = 22.dp, maxHeight = 22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("保存选择（${state.selectedCount}）")
                }
            }
        }
    }
}

@Composable
private fun AlbumPickerHeader(
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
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
                text = "选择学习相册",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "只勾选想在专注学里看到的内容",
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
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun PartialAccessBanner(onIncreaseAccess: () -> Unit) {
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
                style = MaterialTheme.typography.bodyMedium,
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
private fun AlbumPickerContent(
    state: AlbumPickerUiState,
    onToggleAlbum: (com.wyq.focuslearn.library.domain.AlbumId) -> Unit,
    onRefresh: () -> Unit,
) {
    when {
        state.isLoading -> CenterMessage(progress = true, title = "正在查找本地视频相册")
        state.error != null && state.albums.isEmpty() -> ErrorState(state.error, onRefresh)
        state.albums.isEmpty() && state.searchQuery.isNotBlank() -> CenterMessage(
            title = "没有匹配的相册",
            description = "换个关键词试试",
        )
        state.albums.isEmpty() -> CenterMessage(
            title = "没有找到本地视频相册",
            description = if (state.accessScope == VideoAccessScope.PARTIAL) {
                "可以增加授权，或将课程视频保存到本机后刷新"
            } else {
                "将课程视频保存到本机后，再回来刷新"
            },
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.error != null) {
                item(key = "refresh_error") {
                    InlineError(onRefresh)
                }
            }
            items(state.albums, key = { it.id.value }) { album ->
                AlbumRow(album = album, onClick = { onToggleAlbum(album.id) })
            }
        }
    }
}

@Composable
private fun AlbumRow(album: LearningAlbum, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 76.dp)
            .clickable(onClick = onClick),
        color = if (album.isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(16.dp),
        tonalElevation = if (album.isSelected) 0.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = album.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${album.accessibleVideoCount} 个可访问视频",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Checkbox(
                checked = album.isSelected,
                onCheckedChange = { onClick() },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            )
        }
    }
}

@Composable
private fun InlineError(onRefresh: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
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
private fun ErrorState(error: LibraryError, onRefresh: () -> Unit) {
    val description = when (error) {
        LibraryError.PERMISSION_REQUIRED -> "需要视频访问权限才能查找学习相册"
        LibraryError.QUERY_FAILED -> "读取本地视频时遇到问题"
        LibraryError.MEDIA_UNAVAILABLE -> "部分本地视频暂时无法访问"
    }
    CenterMessage(
        title = "暂时无法读取相册",
        description = description,
        action = {
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("重试")
            }
        },
    )
}

@Composable
private fun CenterMessage(
    title: String,
    description: String? = null,
    progress: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (progress) {
            CircularProgressIndicator()
            Spacer(Modifier.height(18.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
        )
        if (description != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}
