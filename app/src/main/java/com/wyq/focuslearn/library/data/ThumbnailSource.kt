package com.wyq.focuslearn.library.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.provider.MediaStore
import android.util.Size
import com.wyq.focuslearn.library.domain.MediaId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ThumbnailSource {
    suspend fun loadThumbnail(
        mediaId: MediaId,
        widthPx: Int,
        heightPx: Int,
    ): Bitmap?
}

class AndroidThumbnailSource(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ThumbnailSource {
    private val contentResolver = context.applicationContext.contentResolver

    override suspend fun loadThumbnail(
        mediaId: MediaId,
        widthPx: Int,
        heightPx: Int,
    ): Bitmap? = withContext(ioDispatcher) {
        runCatching {
            val contentUri = ContentUris.withAppendedId(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                mediaId.value,
            )
            contentResolver.loadThumbnail(
                contentUri,
                Size(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1)),
                null,
            )
        }.getOrNull()
    }
}
