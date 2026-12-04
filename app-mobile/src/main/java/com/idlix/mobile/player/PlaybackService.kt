package com.idlix.mobile.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.idlix.mobile.R
import java.lang.ref.WeakReference

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var wrappedPlayer: Player? = null
    private var fallbackPlayer: ExoPlayer? = null
    private var destroyed = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        // Start in the foreground immediately: the system kills the app if startForeground() does not follow startForegroundService() in time.
        startForeground(NOTIFICATION_ID, placeholderNotification())
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(
                this,
                DefaultMediaNotificationProvider.NotificationIdProvider { _ -> NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.media_playback_channel
            )
        )
        if (synchronized(lock) { attachedPlayer } != null) {
            getOrCreateSession()
        }
        synchronized(lock) { serviceRef = WeakReference(this) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return getOrCreateSession()
    }

    private fun getOrCreateSession(): MediaSession? {
        if (mediaSession != null) return mediaSession
        val player = synchronized(lock) { attachedPlayer }
            ?: ExoPlayer.Builder(this).build().also { fallbackPlayer = it }
        mediaSession = MediaSession.Builder(this, createSessionPlayer(player)).build()
        wrappedPlayer = player
        if (synchronized(lock) { attachedPlayer } == null) {
            synchronized(lock) { scheduleStopLocked() }
        }
        return mediaSession
    }

    fun ensureSession() {
        getOrCreateSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        if (synchronized(lock) { attachedPlayer } == null) {
            stopSelf()
        }
        return result
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        synchronized(lock) { attachedPlayer }?.pause()
        stopServiceNow()
    }

    override fun onDestroy() {
        destroyed = true
        mediaSession?.release()
        mediaSession = null
        wrappedPlayer = null
        fallbackPlayer?.release()
        fallbackPlayer = null
        synchronized(lock) {
            if (serviceRef?.get() === this) serviceRef = null
            cancelPendingStopLocked()
        }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.media_playback_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun placeholderNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Memutar")
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateSessionPlayer(player: Player) {
        if (destroyed) return
        if (wrappedPlayer === player) return
        val session = mediaSession ?: return
        session.player = createSessionPlayer(player)
        wrappedPlayer = player
    }

    private fun createSessionPlayer(player: Player): SessionPlayer {
        return SessionPlayer(
            player = player,
            onSeekToNext = { synchronized(lock) { onSkipToNextListener?.invoke() } },
            onSeekToPrevious = { synchronized(lock) { onSkipToPreviousListener?.invoke() } },
            onStop = {
                player.pause()
                synchronized(lock) { scheduleStopLocked() }
            }
        )
    }

    private fun stopServiceNow() {
        if (destroyed) return
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun swapToIdlePlayer() {
        if (destroyed) return
        if (mediaSession == null) return
        val idle = fallbackPlayer ?: ExoPlayer.Builder(this).build().also { fallbackPlayer = it }
        updateSessionPlayer(idle)
    }

    companion object {
        private const val CHANNEL_ID = "idlix_media_playback"
        private const val NOTIFICATION_ID = 1001
        private const val STOP_DELAY_MS = 300L

        private val lock = Any()
        private val mainHandler = Handler(Looper.getMainLooper())
        private var attachedPlayer: Player? = null
        private var onSkipToNextListener: (() -> Unit)? = null
        private var onSkipToPreviousListener: (() -> Unit)? = null
        private var serviceRef: WeakReference<PlaybackService>? = null
        private var pendingStop: Runnable? = null

        fun attach(
            context: Context,
            player: Player,
            onSkipToNext: () -> Unit,
            onSkipToPrevious: () -> Unit
        ) {
            synchronized(lock) {
                cancelPendingStopLocked()
                val alreadyAttached = attachedPlayer === player
                attachedPlayer = player
                onSkipToNextListener = onSkipToNext
                onSkipToPreviousListener = onSkipToPrevious
                val service = serviceRef?.get()
                if (service != null) {
                    if (!alreadyAttached) service.updateSessionPlayer(player)
                    service.ensureSession()
                } else {
                    val intent = Intent(context.applicationContext, PlaybackService::class.java)
                    try {
                        context.applicationContext.startForegroundService(intent)
                    } catch (e: Exception) {
                        Log.w("PlaybackService", "startForegroundService failed", e)
                    }
                }
            }
        }

        fun detach(player: Player) {
            synchronized(lock) {
                if (attachedPlayer !== player) return
                attachedPlayer = null
                onSkipToNextListener = null
                onSkipToPreviousListener = null
                val service = serviceRef?.get() ?: return
                service.swapToIdlePlayer()
                scheduleStopLocked()
            }
        }

        private fun scheduleStopLocked() {
            cancelPendingStopLocked()
            val stop = Runnable {
                synchronized(lock) {
                    pendingStop = null
                    serviceRef?.get()?.stopServiceNow()
                }
            }
            pendingStop = stop
            mainHandler.postDelayed(stop, STOP_DELAY_MS)
        }

        private fun cancelPendingStopLocked() {
            pendingStop?.let { mainHandler.removeCallbacks(it) }
            pendingStop = null
        }
    }
}

@OptIn(UnstableApi::class)
private class SessionPlayer(
    player: Player,
    private val onSeekToNext: () -> Unit,
    private val onSeekToPrevious: () -> Unit,
    private val onStop: () -> Unit
) : ForwardingPlayer(player) {
    override fun getAvailableCommands(): Player.Commands {
        return super.getAvailableCommands().buildUpon()
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .build()
    }

    override fun seekToNext() {
        onSeekToNext()
    }

    override fun seekToPrevious() {
        onSeekToPrevious()
    }

    override fun stop() {
        onStop()
    }
}
