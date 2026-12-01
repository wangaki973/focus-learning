package com.wyq.focuslearn.library.ui.videos

import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.LibraryError

data class VideoListUiState(
    val albumName: String = "课程视频",
    val videos: List<LearningVideo> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: LibraryError? = null,
    val mediaUnavailable: Boolean = false,
)
