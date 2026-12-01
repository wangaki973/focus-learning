package com.wyq.focuslearn.library.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.wyq.focuslearn.library.domain.VideoAccessScope

class AndroidVideoPermissionSource(
    context: Context,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) : VideoPermissionSource {
    private val appContext = context.applicationContext

    override fun currentAccessScope(
        previouslyRequested: Boolean,
        shouldShowRationale: Boolean,
    ): VideoAccessScope {
        val supportsPartialAccess = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        val snapshot = VideoPermissionSnapshot(
            fullAccessGranted = isGranted(Manifest.permission.READ_MEDIA_VIDEO),
            selectedAccessGranted = supportsPartialAccess &&
                isGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED),
            previouslyRequested = previouslyRequested,
            shouldShowRationale = shouldShowRationale,
            supportsPartialAccess = supportsPartialAccess,
        )
        return VideoPermissionEvaluator.evaluate(snapshot)
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
}
