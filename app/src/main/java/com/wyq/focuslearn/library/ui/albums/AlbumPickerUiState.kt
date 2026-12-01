package com.wyq.focuslearn.library.ui.albums

import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.VideoAccessScope

data class AlbumPickerUiState(
    val accessScope: VideoAccessScope = VideoAccessScope.NOT_REQUESTED,
    val albums: List<LearningAlbum> = emptyList(),
    val searchQuery: String = "",
    val selectedCount: Int = 0,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val error: LibraryError? = null,
)
