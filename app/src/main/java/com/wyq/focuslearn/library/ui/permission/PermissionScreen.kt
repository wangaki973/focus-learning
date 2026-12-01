package com.wyq.focuslearn.library.ui.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.library.domain.VideoAccessScope

@Composable
fun PermissionScreen(
    state: PermissionUiState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        if (state.isChecking) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text(
                    text = "正在检查视频权限",
                    modifier = Modifier.padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            PermissionContent(
                accessScope = state.accessScope,
                onRequestPermission = onRequestPermission,
                onOpenSettings = onOpenSettings,
                onExit = onExit,
                onContinue = onContinue,
            )
        }
    }
}

@Composable
private fun PermissionContent(
    accessScope: VideoAccessScope,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit,
    onContinue: () -> Unit,
) {
    val copy = permissionCopy(accessScope)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = copy.title,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = copy.description,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        if (accessScope == VideoAccessScope.PARTIAL) {
            Spacer(Modifier.height(18.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = "当前只能访问部分视频",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        when (accessScope) {
            VideoAccessScope.NOT_REQUESTED,
            VideoAccessScope.DENIED,
            -> PermissionRequestActions(
                primaryLabel = if (accessScope == VideoAccessScope.NOT_REQUESTED) "继续" else "再次授权",
                onPrimary = onRequestPermission,
                onExit = onExit,
            )

            VideoAccessScope.PERMANENTLY_DENIED -> Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("前往设置")
            }

            VideoAccessScope.FULL,
            VideoAccessScope.PARTIAL,
            -> Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("进入课程库")
            }
        }
    }
}

@Composable
private fun PermissionRequestActions(
    primaryLabel: String,
    onPrimary: () -> Unit,
    onExit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onExit,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
        ) {
            Text("暂不")
        }
        Button(
            onClick = onPrimary,
            modifier = Modifier
                .weight(1.4f)
                .height(52.dp),
        ) {
            Text(primaryLabel)
        }
    }
}

private fun permissionCopy(accessScope: VideoAccessScope): PermissionCopy = when (accessScope) {
    VideoAccessScope.NOT_REQUESTED -> PermissionCopy(
        title = "允许读取本地视频",
        description = "用于识别你选择的学习相册。专注学不读取照片，也不会上传或修改视频。",
    )

    VideoAccessScope.DENIED -> PermissionCopy(
        title = "尚未开启视频权限",
        description = "授权后才能显示本地学习相册。你仍然可以只允许访问部分视频。",
    )

    VideoAccessScope.PERMANENTLY_DENIED -> PermissionCopy(
        title = "无法读取学习视频",
        description = "请在系统设置中允许专注学访问视频，返回后会自动重新检查。",
    )

    VideoAccessScope.FULL -> PermissionCopy(
        title = "视频权限已就绪",
        description = "接下来选择只用于学习的本地视频相册。",
    )

    VideoAccessScope.PARTIAL -> PermissionCopy(
        title = "可以开始选择课程",
        description = "专注学只会显示系统允许访问的视频，你可以随时增加授权。",
    )
}

private data class PermissionCopy(
    val title: String,
    val description: String,
)
