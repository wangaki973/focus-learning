package com.wyq.focuslearn.library.ui.videos

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.library.domain.MediaId

@Composable
fun VideoThumbnail(
    mediaId: MediaId,
    displayName: String,
    loadThumbnail: suspend (MediaId, Int, Int) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = mediaId) {
        value = loadThumbnail(mediaId, 320, 200)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = requireNotNull(thumbnail).asImageBitmap(),
                contentDescription = "$displayName 的视频缩略图",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "视频",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
