package com.wyq.focuslearn.library.domain

@JvmInline
value class AlbumId(val value: Long)

@JvmInline
value class MediaId(val value: Long)

enum class VideoAccessScope {
    NOT_REQUESTED,
    FULL,
    PARTIAL,
    DENIED,
    PERMANENTLY_DENIED,
}

enum class AlbumAvailability {
    AVAILABLE,
    EMPTY,
    UNAVAILABLE,
}

data class LearningAlbum(
    val id: AlbumId,
    val displayName: String,
    val accessibleVideoCount: Int,
    val isSelected: Boolean,
    val availability: AlbumAvailability,
) {
    init {
        require(displayName.isNotBlank()) { "相册名称不能为空" }
        require(accessibleVideoCount >= 0) { "视频数量不能为负数" }
    }
}

data class LearningVideo(
    val id: MediaId,
    val albumId: AlbumId,
    val contentUri: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedEpochSeconds: Long,
) {
    init {
        require(contentUri.startsWith(CONTENT_URI_PREFIX)) { "视频必须使用 content URI" }
        require(displayName.isNotBlank()) { "视频名称不能为空" }
        require(durationMs >= 0L) { "视频时长不能为负数" }
        require(sizeBytes >= 0L) { "视频大小不能为负数" }
        require(dateAddedEpochSeconds >= 0L) { "添加时间不能为负数" }
    }
}

data class PlayableMedia(
    val mediaId: MediaId,
    val contentUri: String,
    val displayName: String,
    val durationMs: Long,
) {
    init {
        require(contentUri.startsWith(CONTENT_URI_PREFIX)) { "可播放媒体必须使用 content URI" }
        require(displayName.isNotBlank()) { "视频名称不能为空" }
        require(durationMs >= 0L) { "视频时长不能为负数" }
    }
}

enum class LibraryError {
    PERMISSION_REQUIRED,
    QUERY_FAILED,
    MEDIA_UNAVAILABLE,
}

sealed interface RefreshResult {
    data class Success(
        val albumCount: Int,
        val videoCount: Int,
    ) : RefreshResult

    data class Failure(val error: LibraryError) : RefreshResult
}

private const val CONTENT_URI_PREFIX = "content://"
