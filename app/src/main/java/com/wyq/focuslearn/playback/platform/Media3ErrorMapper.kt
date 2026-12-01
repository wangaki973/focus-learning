package com.wyq.focuslearn.playback.platform

import androidx.media3.common.PlaybackException
import com.wyq.focuslearn.playback.domain.PlayerError

object Media3ErrorMapper {
    fun map(errorCode: Int): PlayerError = when (errorCode) {
        PlaybackException.ERROR_CODE_PERMISSION_DENIED,
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
        -> PlayerError.PERMISSION_REQUIRED

        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
        -> PlayerError.MEDIA_UNAVAILABLE

        PlaybackException.ERROR_CODE_NOT_SUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        -> PlayerError.UNSUPPORTED_FORMAT

        else -> PlayerError.READ_FAILED
    }
}
