package com.wyq.focuslearn.playback

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wyq.focuslearn.playback.platform.PlaybackSessionOwnerViewModel
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerResourceLifecycleTest {
    @Test
    fun 连续创建并清理十次都会释放播放器() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        repeat(10) {
            val store = ViewModelStore()
            val owner = object : ViewModelStoreOwner {
                override val viewModelStore: ViewModelStore = store
            }
            val viewModel = ViewModelProvider(
                owner,
                ViewModelProvider.AndroidViewModelFactory.getInstance(application),
            )[PlaybackSessionOwnerViewModel::class.java]

            store.clear()

            assertTrue(viewModel.engine.isReleased)
        }
    }
}
