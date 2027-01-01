package com.standby.ios.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.StandByNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object StandByLiveBridge {
    private val _mediaState = MutableStateFlow(MediaPlaybackState())
    val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

    private val _latestNotification = MutableStateFlow<StandByNotification?>(null)
    val latestNotification: StateFlow<StandByNotification?> = _latestNotification.asStateFlow()

    @Volatile
    private var activeController: MediaController? = null

    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, StandByNotificationListener::class.java).flattenToString()
        return enabled.contains(expected) || enabled.contains(context.packageName)
    }

    fun updateMedia(controller: MediaController?, hasAccess: Boolean) {
        activeController = controller
        if (controller == null) {
            _mediaState.value = MediaPlaybackState(hasAccess = hasAccess)
            return
        }
        val metadata = controller.metadata
        val state = controller.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        _mediaState.value = MediaPlaybackState(
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            packageName = controller.packageName ?: "",
            hasAccess = hasAccess
        )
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

    fun playPause() {
        val controller = activeController ?: return
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) controller.transportControls.pause()
        else controller.transportControls.play()
    }

    fun nextTrack() {
        activeController?.transportControls?.skipToNext()
    }

    fun previousTrack() {
        activeController?.transportControls?.skipToPrevious()
    }
}

class StandByNotificationListener : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var currentController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            StandByLiveBridge.updateMedia(currentController, hasAccess = true)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            StandByLiveBridge.updateMedia(currentController, hasAccess = true)
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindController(controllers?.firstOrNull())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(this, StandByNotificationListener::class.java)
        runCatching {
            val controllers = mediaSessionManager?.getActiveSessions(component)
            bindController(controllers?.firstOrNull())
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component)
        }
    }

    override fun onListenerDisconnected() {
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        currentController?.unregisterCallback(controllerCallback)
        currentController = null
        StandByLiveBridge.updateMedia(null, hasAccess = false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.isOngoing || sbn.packageName == packageName) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val appName = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName.substringAfterLast('.'))

        StandByLiveBridge.postNotification(
            StandByNotification(
                id = sbn.key,
                appName = appName,
                title = title,
                text = text,
                timestampMillis = sbn.postTime,
                revealed = false
            )
        )
    }

    private fun bindController(controller: MediaController?) {
        currentController?.unregisterCallback(controllerCallback)
        currentController = controller
        currentController?.registerCallback(controllerCallback)
        StandByLiveBridge.updateMedia(controller, hasAccess = true)
    }
}
