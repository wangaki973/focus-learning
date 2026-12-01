package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.MediaId

object MediaStoreMapper {
    val OTHER_ALBUM_ID = AlbumId(Long.MIN_VALUE)

    fun toAlbums(
        rows: List<MediaStoreRow>,
        selectedAlbumIds: Set<AlbumId>,
    ): List<LearningAlbum> = rows
        .asSequence()
        .filter { it.id > 0L }
        .groupBy(::resolvedAlbumId)
        .map { (albumId, albumRows) ->
            LearningAlbum(
                id = albumId,
                displayName = resolvedAlbumName(albumId, albumRows),
                accessibleVideoCount = albumRows.size,
                isSelected = albumId in selectedAlbumIds,
                availability = AlbumAvailability.AVAILABLE,
            )
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })

    fun toVideos(
        rows: List<MediaStoreRow>,
        albumId: AlbumId,
    ): List<LearningVideo> = rows
        .asSequence()
        .filter { it.id > 0L && resolvedAlbumId(it) == albumId }
        .map { row ->
            LearningVideo(
                id = MediaId(row.id),
                albumId = albumId,
                contentUri = "$VIDEO_CONTENT_URI_PREFIX${row.id}",
                displayName = row.displayName?.takeIf(String::isNotBlank) ?: "未命名视频 ${row.id}",
                durationMs = row.durationMs.coerceAtLeast(0L),
                sizeBytes = row.sizeBytes.coerceAtLeast(0L),
                dateAddedEpochSeconds = row.dateAddedEpochSeconds.coerceAtLeast(0L),
            )
        }
        .sortedWith(
            compareByDescending<LearningVideo> { it.dateAddedEpochSeconds }
                .thenByDescending { it.id.value },
        )
        .toList()

    private fun resolvedAlbumId(row: MediaStoreRow): AlbumId =
        if (row.bucketId == null || row.bucketDisplayName.isNullOrBlank()) {
            OTHER_ALBUM_ID
        } else {
            AlbumId(row.bucketId)
        }

    private fun resolvedAlbumName(
        albumId: AlbumId,
        rows: List<MediaStoreRow>,
    ): String = if (albumId == OTHER_ALBUM_ID) {
        OTHER_ALBUM_NAME
    } else {
        rows.firstNotNullOfOrNull { it.bucketDisplayName?.takeIf(String::isNotBlank) }
            ?: OTHER_ALBUM_NAME
    }

    private const val VIDEO_CONTENT_URI_PREFIX = "content://media/external/video/media/"
    private const val OTHER_ALBUM_NAME = "其他本地视频"
}
