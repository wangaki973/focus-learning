package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.VideoAccessScope

interface VideoPermissionSource {
    fun currentAccessScope(
        previouslyRequested: Boolean,
        shouldShowRationale: Boolean,
    ): VideoAccessScope
}

data class VideoPermissionSnapshot(
    val fullAccessGranted: Boolean = false,
    val selectedAccessGranted: Boolean = false,
    val previouslyRequested: Boolean = false,
    val shouldShowRationale: Boolean = false,
    val supportsPartialAccess: Boolean = true,
)

object VideoPermissionEvaluator {
    fun evaluate(snapshot: VideoPermissionSnapshot): VideoAccessScope = when {
        snapshot.fullAccessGranted -> VideoAccessScope.FULL
        snapshot.supportsPartialAccess && snapshot.selectedAccessGranted -> VideoAccessScope.PARTIAL
        !snapshot.previouslyRequested -> VideoAccessScope.NOT_REQUESTED
        snapshot.shouldShowRationale -> VideoAccessScope.DENIED
        else -> VideoAccessScope.PERMANENTLY_DENIED
    }
}
