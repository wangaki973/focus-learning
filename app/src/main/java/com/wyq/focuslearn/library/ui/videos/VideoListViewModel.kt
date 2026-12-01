package com.wyq.focuslearn.library.ui.videos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.library.domain.RefreshResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VideoListViewModel(
    private val albumId: AlbumId,
    private val repository: LearningLibraryRepository,
) : ViewModel() {
    private val isRefreshing = MutableStateFlow(false)
    private val hasLoaded = MutableStateFlow(false)
    private val error = MutableStateFlow<LibraryError?>(null)
    private val mediaUnavailable = MutableStateFlow(false)
    private val openEventsChannel = Channel<PlayableMedia>(Channel.BUFFERED)

    val openEvents = openEventsChannel.receiveAsFlow()

    private val contentState = combine(
        repository.observeVideos(albumId),
        repository.observeSelectedAlbums(),
        isRefreshing,
        hasLoaded,
        error,
    ) { videos, albums, refreshing, loaded, currentError ->
        VideoListUiState(
            albumName = albums.firstOrNull { it.id == albumId }?.displayName ?: "课程视频",
            videos = videos,
            isLoading = refreshing && !loaded,
            isRefreshing = refreshing && loaded,
            error = currentError,
        )
    }

    val state: StateFlow<VideoListUiState> = combine(
        contentState,
        mediaUnavailable,
    ) { content, unavailable ->
        content.copy(mediaUnavailable = unavailable)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = VideoListUiState(isLoading = true),
    )

    init {
        refresh()
    }

    fun refresh() {
        if (isRefreshing.value) return
        isRefreshing.value = true
        viewModelScope.launch {
            error.value = null
            mediaUnavailable.value = false
            when (val result = repository.refresh()) {
                is RefreshResult.Success -> Unit
                is RefreshResult.Failure -> error.value = result.error
            }
            hasLoaded.value = true
            isRefreshing.value = false
        }
    }

    fun openVideo(mediaId: MediaId) {
        viewModelScope.launch {
            mediaUnavailable.value = false
            val playableMedia = runCatching { repository.getPlayableMedia(mediaId) }.getOrNull()
            if (playableMedia == null) {
                mediaUnavailable.value = true
            } else {
                openEventsChannel.send(playableMedia)
            }
        }
    }

    companion object {
        fun factory(
            albumId: AlbumId,
            repository: LearningLibraryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(VideoListViewModel::class.java))
                return VideoListViewModel(albumId, repository) as T
            }
        }
    }
}
