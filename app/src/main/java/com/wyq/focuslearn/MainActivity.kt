package com.wyq.focuslearn

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.data.AndroidMediaStoreSource
import com.wyq.focuslearn.library.data.AndroidThumbnailSource
import com.wyq.focuslearn.library.data.AndroidVideoPermissionSource
import com.wyq.focuslearn.library.data.DataStoreAlbumSelectionStore
import com.wyq.focuslearn.library.data.DefaultLearningLibraryRepository
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.VideoAccessScope
import com.wyq.focuslearn.library.ui.permission.PermissionScreen
import com.wyq.focuslearn.library.ui.permission.PermissionViewModel
import com.wyq.focuslearn.navigation.FocusLearnNavHost
import com.wyq.focuslearn.playback.data.DataStorePlaybackProgressRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val permissionPreferences by lazy {
        getSharedPreferences("video_permission", MODE_PRIVATE)
    }
    private val permissionViewModel: PermissionViewModel by viewModels {
        PermissionViewModel.factory(AndroidVideoPermissionSource(this))
    }
    private val libraryRepository: LearningLibraryRepository by lazy {
        DefaultLearningLibraryRepository(
            accessScope = permissionViewModel.state
                .map { it.accessScope }
                .distinctUntilChanged(),
            mediaStoreSource = AndroidMediaStoreSource(this),
            selectionStore = DataStoreAlbumSelectionStore(this),
        )
    }
    private val thumbnailSource by lazy { AndroidThumbnailSource(this) }
    private val playbackProgressRepository by lazy {
        DataStorePlaybackProgressRepository(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusLearnTheme {
                PermissionRoute()
            }
        }
    }

    @Composable
    private fun PermissionRoute() {
        val state by permissionViewModel.state.collectAsStateWithLifecycle()
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {
            refreshPermissionState()
        }

        DisposableEffect(lifecycle) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refreshPermissionState()
                }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }

        if (
            state.accessScope == VideoAccessScope.FULL ||
            state.accessScope == VideoAccessScope.PARTIAL
        ) {
            FocusLearnNavHost(
                repository = libraryRepository,
                playbackProgressRepository = playbackProgressRepository,
                loadThumbnail = thumbnailSource::loadThumbnail,
                onIncreaseAccess = {
                    permissionPreferences.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
                    launcher.launch(videoPermissions())
                },
            )
        } else {
            PermissionScreen(
                state = state,
                onRequestPermission = {
                    permissionPreferences.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
                    launcher.launch(videoPermissions())
                },
                onOpenSettings = {
                    startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:$packageName"),
                        ),
                    )
                },
                onExit = ::finish,
                onContinue = {},
            )
        }
    }

    private fun refreshPermissionState() {
        permissionViewModel.refresh(
            previouslyRequested = permissionPreferences.getBoolean(KEY_PERMISSION_REQUESTED, false),
            shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.READ_MEDIA_VIDEO,
            ),
        )
        val scope = permissionViewModel.state.value.accessScope
        if (scope == VideoAccessScope.FULL || scope == VideoAccessScope.PARTIAL) {
            lifecycleScope.launch { libraryRepository.refresh() }
        }
    }

    private fun videoPermissions(): Array<String> = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    ) {
        arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
    } else {
        arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
    }

    private companion object {
        const val KEY_PERMISSION_REQUESTED = "requested"
    }
}
