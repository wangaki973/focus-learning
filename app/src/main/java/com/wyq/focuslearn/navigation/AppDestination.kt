package com.wyq.focuslearn.navigation

import android.net.Uri
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia

sealed interface AppDestination {
    val route: String

    data object Home : AppDestination {
        override val route = "home"
    }

    data object AlbumPicker : AppDestination {
        override val route = "albums"
    }

    data object VideoList : AppDestination {
        const val ARG_ALBUM_ID = "albumId"
        override val route = "videos/{$ARG_ALBUM_ID}"

        fun createRoute(albumId: AlbumId): String = "videos/${albumId.value}"
    }

    data object Player : AppDestination {
        const val ARG_MEDIA_ID = "mediaId"
        const val ARG_DURATION = "duration"
        const val ARG_URI = "uri"
        const val ARG_TITLE = "title"
        override val route = "player/{$ARG_MEDIA_ID}/{$ARG_DURATION}?uri={$ARG_URI}&title={$ARG_TITLE}"

        fun createRoute(media: PlayableMedia): String = buildString {
            append("player/")
            append(media.mediaId.value)
            append('/')
            append(media.durationMs)
            append("?uri=")
            append(Uri.encode(media.contentUri))
            append("&title=")
            append(Uri.encode(media.displayName))
        }

        fun fromArguments(arguments: android.os.Bundle?): PlayableMedia? = runCatching {
            val mediaId = requireNotNull(arguments?.getString(ARG_MEDIA_ID)).toLong()
            val duration = requireNotNull(arguments.getString(ARG_DURATION)).toLong()
            val uri = Uri.decode(requireNotNull(arguments.getString(ARG_URI)))
            val title = Uri.decode(requireNotNull(arguments.getString(ARG_TITLE)))
            PlayableMedia(MediaId(mediaId), uri, title, duration)
        }.getOrNull()
    }
}
