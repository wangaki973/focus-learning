package com.wyq.focuslearn.library.ui.permission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.wyq.focuslearn.library.data.VideoPermissionSource
import com.wyq.focuslearn.library.domain.VideoAccessScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PermissionViewModel(
    private val permissionSource: VideoPermissionSource,
) : ViewModel() {
    private val _state = MutableStateFlow(
        PermissionUiState(
            accessScope = VideoAccessScope.NOT_REQUESTED,
            isChecking = true,
        ),
    )
    val state: StateFlow<PermissionUiState> = _state.asStateFlow()

    fun refresh(
        previouslyRequested: Boolean,
        shouldShowRationale: Boolean,
    ) {
        _state.value = PermissionUiState(
            accessScope = permissionSource.currentAccessScope(
                previouslyRequested = previouslyRequested,
                shouldShowRationale = shouldShowRationale,
            ),
        )
    }

    companion object {
        fun factory(permissionSource: VideoPermissionSource): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(PermissionViewModel::class.java))
                    return PermissionViewModel(permissionSource) as T
                }
            }
    }
}
