package com.wyq.focuslearn.library.ui.permission

import com.wyq.focuslearn.library.domain.VideoAccessScope

data class PermissionUiState(
    val accessScope: VideoAccessScope,
    val isChecking: Boolean = false,
)
