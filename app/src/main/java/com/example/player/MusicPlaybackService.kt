package com.example.player

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.TrackEntity
import com.example.util.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground mediaPlayback service that displays the dynamic white / crimson
 * Nova Music player card in the Android notification shade and lock screen.
 * Keeps music playing smoothly when the user returns to the home screen or locks the device.
 */
class MusicPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var engine: NovaPlaybackEngine
    private lateinit var notificationManager: NotificationManager

    private var lastVisualSignature: String = ""
    private var lastProgressSecond: Long = -1L
    private var isInForeground = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        engine = NovaPlaybackEngine.get(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        ensureNotificationChannel()
        observePlaybackState()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> engine.togglePlayPause()
            ACTION_RESTART -> engine.restartTrack()
            ACTION_TOGGLE_LOOP -> engine.toggleLoop()
            ACTION_PREV -> engine.playPrevious()
            ACTION_NEXT -> engine.playNext()
            ACTION_STOP -> {
                engine.savePlaybackMemory()
                if (engine.playback.value.isPlaying) {
                    engine.togglePlayPause()
                }
                stopForegroundCompat(removeNotification = true)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SYNC, null -> Unit
        }

        val track = engine.currentTrack.value
        val snap = engine.playback.value
        if (track == null) {
            stopForegroundCompat(removeNotification = true)
            stopSelf()
            return START_NOT_STICKY
        }

        postNotification(track, snap, force = true)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        engine.savePlaybackMemory()
        if (!engine.playback.value.isPlaying) {
            stopForegroundCompat(removeNotification = true)
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        isRunning = false
        isInForeground = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observePlaybackState() {
        serviceScope.launch {
            combine(engine.currentTrack, engine.playback) { track, snap ->
                track to snap
            }.collect { (track, snap) ->
                if (track == null) {
                    stopForegroundCompat(removeNotification = true)
                    stopSelf()
                    return@collect
                }
                val visualSignature = buildString {
                    append(track.id)
                    append('|')
                    append(track.title)
                    append('|')
                    append(track.coverImagePath.orEmpty())
                    append('|')
                    append(snap.isPlaying)
                    append('|')
                    append(snap.isLooping)
                    append('|')
                    append(snap.durationMs)
                }
                val currentSecond = (snap.currentPositionMs / 1000L).coerceAtLeast(0L)
                val shouldUpdate = visualSignature != lastVisualSignature || currentSecond != lastProgressSecond
                if (shouldUpdate) {
                    lastVisualSignature = visualSignature
                    lastProgressSecond = currentSecond
                    postNotification(track, snap, force = false)
                }
            }
        }
    }

    private fun postNotification(
        track: TrackEntity,
        snap: PlaybackSnapshot,
        force: Boolean,
    ) {
        val notification = buildNotification(track, snap)
        val wantsForeground = snap.isPlaying || snap.isPreparing

        if (wantsForeground) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isInForeground = true
            } catch (_: Exception) {
                isInForeground = false
                notifyIfPermitted(notification)
            }
        } else {
            if (isInForeground) {
                stopForegroundCompat(removeNotification = false)
            }
            if (force || isRunning) {
                notifyIfPermitted(notification)
            }
        }
    }

    private fun notifyIfPermitted(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        try {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        isInForeground = false
        val flags = if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH
        try {
            stopForeground(flags)
        } catch (_: Exception) {
            if (removeNotification) {
                notificationManager.cancel(NOTIFICATION_ID)
            }
        }
    }

    private fun buildNotification(
        track: TrackEntity,
        snap: PlaybackSnapshot,
    ): Notification {
        val density = resources.displayMetrics.density
        val compactDiscPx = (64 * density).toInt().coerceIn(128, 280)
        val expandedDiscPx = (96 * density).toInt().coerceIn(192, 384)

        val compactDiscBitmap = DiscNotificationArtRenderer.renderDiscBitmap(
            context = this,
            coverImagePath = track.coverImagePath,
            sizePx = compactDiscPx,
        )
        val expandedDiscBitmap = DiscNotificationArtRenderer.renderDiscBitmap(
            context = this,
            coverImagePath = track.coverImagePath,
            sizePx = expandedDiscPx,
        )

        val subtitle = when {
            snap.isPlaying && snap.isLooping -> getString(R.string.notif_subtitle_looping)
            snap.isPlaying -> getString(R.string.notif_subtitle_playing)
            snap.isLooping -> getString(R.string.notif_subtitle_looping)
            else -> getString(R.string.notif_subtitle_paused)
        }

        val durationMs = snap.durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(0L)
        val positionMs = snap.currentPositionMs.coerceIn(0L, durationMs.coerceAtLeast(snap.currentPositionMs))
        val progress = if (durationMs > 0L) {
            ((positionMs * 1000L) / durationMs).toInt().coerceIn(0, 1000)
        } else {
            0
        }

        val compactViews = RemoteViews(packageName, R.layout.notification_music_compact).apply {
            setImageViewBitmap(R.id.notif_disc_image, compactDiscBitmap)
            bindCommonControls(this, track, subtitle, snap)
        }

        val expandedViews = RemoteViews(packageName, R.layout.notification_music_expanded).apply {
            setImageViewBitmap(R.id.notif_disc_image, expandedDiscBitmap)
            bindCommonControls(this, track, subtitle, snap)
            setProgressBar(R.id.notif_progress, 1000, progress, false)
            setTextViewText(R.id.notif_time_current, formatDuration(positionMs))
            setTextViewText(
                R.id.notif_time_total,
                if (durationMs > 0L) formatDuration(durationMs) else getString(R.string.notif_time_zero),
            )
        }

        val contentIntent = PendingIntent.getActivity(
            this,
            REQ_CONTENT,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_music_small)
            .setColor(0xFFE60023.toInt())
            .setContentTitle(track.title)
            .setContentText(subtitle)
            .setContentIntent(contentIntent)
            .setCustomContentView(compactViews)
            .setCustomBigContentView(expandedViews)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .build()
    }

    private fun bindCommonControls(
        views: RemoteViews,
        track: TrackEntity,
        subtitle: String,
        snap: PlaybackSnapshot,
    ) {
        views.setTextViewText(R.id.notif_title, track.title.uppercase(Locale.getDefault()))
        views.setTextViewText(R.id.notif_subtitle, subtitle)

        // Play / Pause dynamic red center button
        views.setImageViewResource(
            R.id.notif_btn_play_pause,
            if (snap.isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play,
        )
        views.setContentDescription(
            R.id.notif_btn_play_pause,
            getString(if (snap.isPlaying) R.string.cd_pause else R.string.cd_play),
        )

        // Loop toggle highlight
        views.setImageViewResource(
            R.id.notif_btn_loop,
            if (snap.isLooping) R.drawable.ic_notif_loop_active else R.drawable.ic_notif_loop,
        )
        views.setInt(
            R.id.notif_btn_loop,
            "setBackgroundResource",
            if (snap.isLooping) R.drawable.bg_notif_loop_active else R.drawable.bg_notif_secondary_button,
        )
        views.setContentDescription(
            R.id.notif_btn_loop,
            getString(if (snap.isLooping) R.string.cd_loop_on else R.string.cd_loop_off),
        )

        // Wire PendingIntents to service actions
        views.setOnClickPendingIntent(R.id.notif_btn_prev, servicePendingIntent(ACTION_PREV, REQ_PREV))
        views.setOnClickPendingIntent(R.id.notif_btn_loop, servicePendingIntent(ACTION_TOGGLE_LOOP, REQ_LOOP))
        views.setOnClickPendingIntent(R.id.notif_btn_play_pause, servicePendingIntent(ACTION_PLAY_PAUSE, REQ_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.notif_btn_restart, servicePendingIntent(ACTION_RESTART, REQ_RESTART))
        views.setOnClickPendingIntent(R.id.notif_btn_next, servicePendingIntent(ACTION_NEXT, REQ_NEXT))
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = notificationManager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.notif_channel_desc)
                    setShowBadge(false)
                    enableLights(false)
                    enableVibration(false)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "nova_music_playback_channel"
        const val NOTIFICATION_ID = 1007

        const val ACTION_SYNC = "com.example.novamusic.ACTION_SYNC"
        const val ACTION_PLAY_PAUSE = "com.example.novamusic.ACTION_PLAY_PAUSE"
        const val ACTION_RESTART = "com.example.novamusic.ACTION_RESTART"
        const val ACTION_TOGGLE_LOOP = "com.example.novamusic.ACTION_TOGGLE_LOOP"
        const val ACTION_PREV = "com.example.novamusic.ACTION_PREV"
        const val ACTION_NEXT = "com.example.novamusic.ACTION_NEXT"
        const val ACTION_STOP = "com.example.novamusic.ACTION_STOP"

        private const val REQ_CONTENT = 10
        private const val REQ_PREV = 11
        private const val REQ_LOOP = 12
        private const val REQ_PLAY_PAUSE = 13
        private const val REQ_RESTART = 14
        private const val REQ_NEXT = 15

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
