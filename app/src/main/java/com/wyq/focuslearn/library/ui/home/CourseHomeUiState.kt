package com.wyq.focuslearn.library.ui.home

import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.VideoAccessScope

data class CourseHomeUiState(
    val accessScope: VideoAccessScope = VideoAccessScope.NOT_REQUESTED,
    val albums: List<LearningAlbum> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: LibraryError? = null,
)
