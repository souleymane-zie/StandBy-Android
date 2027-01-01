package com.standby.ios.data.system

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.StandByNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-permission media controller & in-memory preview banner holder.
 * Replaces NotificationListenerService to remain fully compatible with Google Play Protect.
 */
class MediaControlHelper(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _mediaState = MutableStateFlow(
        MediaPlaybackState(
            title = "",
            artist = "Spotify • YouTube Music • Apple Music",
            isPlaying = audioManager?.isMusicActive == true,
            hasAccess = true
        )
    )
    val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

    private val _latestNotification = MutableStateFlow<StandByNotification?>(null)
    val latestNotification: StateFlow<StandByNotification?> = _latestNotification.asStateFlow()

    fun refreshPlaybackState() {
        val active = audioManager?.isMusicActive == true
        val current = _mediaState.value
        if (current.isPlaying != active || !current.hasAccess) {
            _mediaState.value = current.copy(
                isPlaying = active,
                hasAccess = true
            )
        }
    }

    fun playPause() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        val next = !_mediaState.value.isPlaying
        _mediaState.value = _mediaState.value.copy(isPlaying = next, hasAccess = true)
    }

    fun nextTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previousTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun postNotification(notif: StandByNotification) {
        _latestNotification.value = notif
    }

    fun revealNotification() {
        _latestNotification.value = _latestNotification.value?.copy(revealed = true)
    }

    fun dismissNotification() {
        _latestNotification.value = null
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }
}
