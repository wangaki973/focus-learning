package com.wyq.focuslearn.library.ui.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.RefreshResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlbumPickerViewModel(
    private val repository: LearningLibraryRepository,
) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val draftSelection = MutableStateFlow<List<AlbumId>?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val hasLoaded = MutableStateFlow(false)
    private val isSaving = MutableStateFlow(false)
    private val error = MutableStateFlow<LibraryError?>(null)
    private val saveEventsChannel = Channel<Unit>(Channel.BUFFERED)

    val saveEvents = saveEventsChannel.receiveAsFlow()

    private val persistedSelection = repository.observeSelectedAlbums()
        .map { albums -> albums.map { it.id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val libraryState = combine(
        repository.observeAvailableAlbums(),
        persistedSelection,
        repository.observeAccessScope(),
    ) { availableAlbums, selectedIds, accessScope ->
        LibraryState(availableAlbums, selectedIds, accessScope)
    }

    private val contentState = combine(
        libraryState,
        draftSelection,
        searchQuery,
    ) { library, draft, query ->
        val selectedIds = draft ?: library.persistedSelection
        val selectedSet = selectedIds.toSet()
        val filteredAlbums = library.availableAlbums
            .asSequence()
            .filter { query.isBlank() || it.displayName.contains(query.trim(), ignoreCase = true) }
            .map { it.copy(isSelected = it.id in selectedSet) }
            .toList()

        AlbumPickerContent(
            accessScope = library.accessScope,
            albums = filteredAlbums,
            selectedIds = selectedIds,
            searchQuery = query,
        )
    }

    val state: StateFlow<AlbumPickerUiState> = combine(
        contentState,
        isRefreshing,
        hasLoaded,
        isSaving,
        error,
    ) { content, refreshing, loaded, saving, currentError ->
        AlbumPickerUiState(
            accessScope = content.accessScope,
            albums = content.albums,
            searchQuery = content.searchQuery,
            selectedCount = content.selectedIds.size,
            isLoading = refreshing && !loaded,
            isRefreshing = refreshing && loaded,
            isSaving = saving,
            error = currentError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlbumPickerUiState(isLoading = true),
    )

    init {
        refresh()
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun toggleAlbum(albumId: AlbumId) {
        val current = draftSelection.value ?: persistedSelection.value
        draftSelection.value = if (albumId in current) {
            current.filterNot { it == albumId }
        } else {
            current + albumId
        }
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

    fun save() {
        if (isSaving.value) return
        viewModelScope.launch {
            isSaving.value = true
            repository.saveSelection(draftSelection.value ?: persistedSelection.value)
            isSaving.value = false
            saveEventsChannel.send(Unit)
        }
    }

    companion object {
        fun factory(repository: LearningLibraryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AlbumPickerViewModel::class.java))
                    return AlbumPickerViewModel(repository) as T
                }
            }
    }
}

private data class LibraryState(
    val availableAlbums: List<LearningAlbum>,
    val persistedSelection: List<AlbumId>,
    val accessScope: com.wyq.focuslearn.library.domain.VideoAccessScope,
)

private data class AlbumPickerContent(
    val accessScope: com.wyq.focuslearn.library.domain.VideoAccessScope =
        com.wyq.focuslearn.library.domain.VideoAccessScope.NOT_REQUESTED,
    val albums: List<LearningAlbum> = emptyList(),
    val selectedIds: List<AlbumId> = emptyList(),
    val searchQuery: String = "",
)
