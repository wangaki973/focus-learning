package com.wyq.focuslearn.library.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.RefreshResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CourseHomeViewModel(
    private val repository: LearningLibraryRepository,
) : ViewModel() {
    private val isRefreshing = MutableStateFlow(false)
    private val hasLoaded = MutableStateFlow(false)
    private val error = MutableStateFlow<LibraryError?>(null)

    val state: StateFlow<CourseHomeUiState> = combine(
        repository.observeSelectedAlbums(),
        repository.observeAccessScope(),
        isRefreshing,
        hasLoaded,
        error,
    ) { albums, accessScope, refreshing, loaded, currentError ->
        CourseHomeUiState(
            accessScope = accessScope,
            albums = albums,
            isLoading = refreshing && !loaded,
            isRefreshing = refreshing && loaded,
            error = currentError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CourseHomeUiState(isLoading = true),
    )

    init {
        refresh()
    }

    fun refresh() {
        if (isRefreshing.value) return
        isRefreshing.value = true
        viewModelScope.launch {
            error.value = null
            when (val result = repository.refresh()) {
                is RefreshResult.Success -> Unit
                is RefreshResult.Failure -> error.value = result.error
            }
            hasLoaded.value = true
            isRefreshing.value = false
        }
    }

    companion object {
        fun factory(repository: LearningLibraryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(CourseHomeViewModel::class.java))
                    return CourseHomeViewModel(repository) as T
                }
            }
    }
}
