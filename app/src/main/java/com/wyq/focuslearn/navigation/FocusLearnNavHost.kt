package com.wyq.focuslearn.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.ui.albums.AlbumPickerScreen
import com.wyq.focuslearn.library.ui.albums.AlbumPickerViewModel
import com.wyq.focuslearn.library.ui.home.CourseHomeScreen
import com.wyq.focuslearn.library.ui.home.CourseHomeViewModel
import com.wyq.focuslearn.library.ui.videos.VideoListScreen
import com.wyq.focuslearn.library.ui.videos.VideoListViewModel
import com.wyq.focuslearn.playback.domain.PlaybackProgressRepository
import com.wyq.focuslearn.playback.ui.PlayerRoute

@Composable
fun FocusLearnNavHost(
    repository: LearningLibraryRepository,
    playbackProgressRepository: PlaybackProgressRepository,
    loadThumbnail: suspend (MediaId, Int, Int) -> Bitmap?,
    onIncreaseAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(AppDestination.Home.route) {
                val homeViewModel: CourseHomeViewModel = viewModel(
                    factory = CourseHomeViewModel.factory(repository),
                )
                val state by homeViewModel.state.collectAsStateWithLifecycle()
                CourseHomeScreen(
                    state = state,
                    onManageAlbums = { navController.navigate(AppDestination.AlbumPicker.route) },
                    onOpenAlbum = { albumId ->
                        navController.navigate(AppDestination.VideoList.createRoute(albumId))
                    },
                    onRefresh = homeViewModel::refresh,
                    onIncreaseAccess = onIncreaseAccess,
                )
            }

            composable(AppDestination.AlbumPicker.route) {
                val pickerViewModel: AlbumPickerViewModel = viewModel(
                    factory = AlbumPickerViewModel.factory(repository),
                )
                val state by pickerViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(pickerViewModel) {
                    pickerViewModel.saveEvents.collect {
                        navController.popBackStack()
                        snackbarHostState.showSnackbar("学习相册已更新")
                    }
                }
                AlbumPickerScreen(
                    state = state,
                    onToggleAlbum = pickerViewModel::toggleAlbum,
                    onSearchQueryChange = pickerViewModel::onSearchQueryChange,
                    onSave = pickerViewModel::save,
                    onRefresh = pickerViewModel::refresh,
                    onBack = { navController.popBackStack() },
                    onIncreaseAccess = onIncreaseAccess,
                )
            }

            composable(AppDestination.VideoList.route) { backStackEntry ->
                val albumId = AlbumId(
                    backStackEntry.arguments
                        ?.getString(AppDestination.VideoList.ARG_ALBUM_ID)
                        ?.toLongOrNull()
                        ?: 0L,
                )
                val videoListViewModel: VideoListViewModel = viewModel(
                    factory = VideoListViewModel.factory(albumId, repository),
                )
                val state by videoListViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(videoListViewModel) {
                    videoListViewModel.openEvents.collect { media ->
                        navController.navigate(AppDestination.Player.createRoute(media))
                    }
                }
                VideoListScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onRefresh = videoListViewModel::refresh,
                    onOpenVideo = videoListViewModel::openVideo,
                    loadThumbnail = loadThumbnail,
                )
            }

            composable(AppDestination.Player.route) { backStackEntry ->
                val media = AppDestination.Player.fromArguments(backStackEntry.arguments)
                if (media != null) {
                    PlayerRoute(
                        media = media,
                        progressRepository = playbackProgressRepository,
                        onBack = { navController.popBackStack() },
                        onRestorePermission = onIncreaseAccess,
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }
        }
    }
}
