package com.wyq.focuslearn.library.data

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.provider.MediaStore
import com.wyq.focuslearn.library.domain.LibraryError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidMediaStoreSource internal constructor(
    private val queryRows: () -> List<MediaStoreRow>,
    private val ioDispatcher: CoroutineDispatcher,
) : MediaStoreSource {
    constructor(
        context: Context,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(
        queryRows = { queryVideoRows(context.applicationContext.contentResolver) },
        ioDispatcher = ioDispatcher,
    )

    override suspend fun readRows(): MediaStoreReadResult = withContext(ioDispatcher) {
        try {
            MediaStoreReadResult.Success(queryRows())
        } catch (_: SecurityException) {
            MediaStoreReadResult.Failure(LibraryError.PERMISSION_REQUIRED)
        } catch (_: Exception) {
            MediaStoreReadResult.Failure(LibraryError.QUERY_FAILED)
        }
    }

    companion object {
        val VIDEO_PROJECTION = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )

        private fun queryVideoRows(contentResolver: ContentResolver): List<MediaStoreRow> {
            val sortOrder =
                "${MediaStore.Video.Media.DATE_ADDED} DESC, ${MediaStore.Video.Media._ID} DESC"
            return contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                VIDEO_PROJECTION,
                null,
                null,
                sortOrder,
            )?.use(::readRows) ?: emptyList()
        }

        private fun readRows(cursor: Cursor): List<MediaStoreRow> {
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

            return buildList {
                while (cursor.moveToNext()) {
                    add(
                        MediaStoreRow(
                            id = cursor.getLong(idColumn),
                            bucketId = cursor.getNullableLong(bucketIdColumn),
                            bucketDisplayName = cursor.getNullableString(bucketNameColumn),
                            displayName = cursor.getNullableString(nameColumn),
                            durationMs = cursor.getLongOrZero(durationColumn),
                            sizeBytes = cursor.getLongOrZero(sizeColumn),
                            dateAddedEpochSeconds = cursor.getLongOrZero(dateAddedColumn),
                        ),
                    )
                }
            }
        }

        private fun Cursor.getNullableLong(columnIndex: Int): Long? =
            if (isNull(columnIndex)) null else getLong(columnIndex)

        private fun Cursor.getNullableString(columnIndex: Int): String? =
            if (isNull(columnIndex)) null else getString(columnIndex)

        private fun Cursor.getLongOrZero(columnIndex: Int): Long =
            if (isNull(columnIndex)) 0L else getLong(columnIndex)
    }
}
