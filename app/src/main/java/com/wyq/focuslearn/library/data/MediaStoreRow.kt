package com.wyq.focuslearn.library.data

data class MediaStoreRow(
    val id: Long,
    val bucketId: Long?,
    val bucketDisplayName: String?,
    val displayName: String?,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedEpochSeconds: Long,
)
