package com.wyq.focuslearn.playback.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.playback.domain.PlaybackProgress
import com.wyq.focuslearn.playback.domain.PlaybackProgressRepository
import com.wyq.focuslearn.playback.domain.PlaybackRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playbackProgressDataStore by preferencesDataStore(name = "playback_progress")

class DataStorePlaybackProgressRepository(context: Context) : PlaybackProgressRepository {
    private val dataStore = context.applicationContext.playbackProgressDataStore

    override fun observeProgress(mediaId: MediaId): Flow<PlaybackProgress?> =
        dataStore.data.map { preferences ->
            preferences[progressKey(mediaId)]
                ?.let(PlaybackProgressCodec::decode)
                ?.takeIf { it.mediaId == mediaId }
        }

    override suspend fun saveProgress(progress: PlaybackProgress) {
        dataStore.edit { preferences ->
            preferences[progressKey(progress.mediaId)] = PlaybackProgressCodec.encode(progress)
        }
    }

    override fun observeDefaultSpeed(): Flow<Float> = dataStore.data.map { preferences ->
        PlaybackRules.normalizeStoredSpeed(preferences[DEFAULT_SPEED] ?: PlaybackRules.DEFAULT_SPEED)
    }

    override suspend fun saveDefaultSpeed(speed: Float) {
        dataStore.edit { preferences ->
            preferences[DEFAULT_SPEED] = PlaybackRules.requireAllowedSpeed(speed)
        }
    }

    private fun progressKey(mediaId: MediaId) =
        stringPreferencesKey("media_${mediaId.value}")

    private companion object {
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
    }
}
