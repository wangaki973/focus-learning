package com.wyq.focuslearn.playback.platform

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.wyq.focuslearn.playback.domain.PlaybackController

class PlaybackSessionOwnerViewModel(application: Application) : AndroidViewModel(application) {
    val engine = Media3PlaybackEngine(application)
    val controller: PlaybackController = engine

    override fun onCleared() {
        engine.release()
    }
}
