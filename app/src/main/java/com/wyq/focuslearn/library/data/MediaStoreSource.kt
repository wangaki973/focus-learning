package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.LibraryError

interface MediaStoreSource {
    suspend fun readRows(): MediaStoreReadResult
}

sealed interface MediaStoreReadResult {
    data class Success(val rows: List<MediaStoreRow>) : MediaStoreReadResult

    data class Failure(val error: LibraryError) : MediaStoreReadResult
}
