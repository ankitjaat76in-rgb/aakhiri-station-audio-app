package com.aakhiristation.app.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.aakhiristation.app.AudioStoryApplication
import com.aakhiristation.app.MainActivity
import com.aakhiristation.app.R
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * True Android Foreground Service powered by Media3 ExoPlayer & MediaSessionService.
 *
 * Guarantees:
 * - Uninterrupted playback when the app is minimized, switched, or screen is turned off
 * - Partial CPU WakeLock via C.WAKE_MODE_LOCAL
 * - Audio focus management & headphone unplug auto-pause (handleAudioBecomingNoisy)
 * - Automatic lock-screen / notification shade controls (Play, Pause, Prev, Next, Seekbar)
 * - Seamless Auto-Advance across all 10 parts even while the phone is locked
 * - Local listening progress persistence every 2 seconds & on track transitions
 */
@OptIn(UnstableApi::class)
class AudioPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressSaverJob: Job? = null

    private val app get() = application as AudioStoryApplication

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()

        exoPlayer.pauseAtEndOfMediaItems = !app.preferencesStore.autoAdvance.value
        exoPlayer.addListener(playerListener)
        player = exoPlayer

        // Load full 10-part playlist so auto-advance works natively inside the service even if UI dies
        val items = buildPlaylistItems()
        exoPlayer.setMediaItems(items, /* resetPosition = */ true)
        exoPlayer.prepare()

        // Tapping notification re-opens MainActivity seamlessly
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val callback = object : MediaSession.Callback {
            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    ACTION_SET_AUTO_ADVANCE -> {
                        val enabled = args.getBoolean(EXTRA_ENABLED, true)
                        exoPlayer.pauseAtEndOfMediaItems = !enabled
                        app.preferencesStore.setAutoAdvance(enabled)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_REWIND_10 -> {
                        exoPlayer.seekBack()
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_FORWARD_10 -> {
                        exoPlayer.seekForward()
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }
        }

        val session = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(openAppIntent)
            .setCallback(callback)
            .build()
        mediaSession = session

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_stat_station)
        setMediaNotificationProvider(notificationProvider)

        startProgressSaver()
    }

    private fun buildPlaylistItems(): List<MediaItem> {
        val series = app.storyRepository.loadDemoSeries()
        val artworkUri = Uri.parse("android.resource://$packageName/${R.drawable.cover_now_playing}")
        return series.episodes.map { ep ->
            val metadata = MediaMetadata.Builder()
                .setTitle("Part ${ep.partNumber}: ${ep.title}")
                .setArtist(series.title)
                .setAlbumTitle("${series.title} • ${series.genre}")
                .setDisplayTitle("Part ${ep.partNumber}: ${ep.title}")
                .setSubtitle("${series.hindiTitle} • Multi-Voice Audio Drama")
                .setArtworkUri(artworkUri)
                .setTrackNumber(ep.partNumber)
                .setTotalTrackCount(series.episodes.size)
                .setIsPlayable(true)
                .build()

            MediaItem.Builder()
                .setMediaId(ep.id)
                .setUri(Uri.parse("asset:///${ep.assetPath}"))
                .setMediaMetadata(metadata)
                .build()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                // Previous track finished naturally: mark it completed!
                val p = player ?: return
                val prevIdx = (p.currentMediaItemIndex - 1).coerceAtLeast(0)
                if (prevIdx != p.currentMediaItemIndex) {
                    val prevId = p.getMediaItemAt(prevIdx).mediaId
                    val prevEp = app.storyRepository.loadDemoSeries().episodes.find { it.id == prevId }
                    app.preferencesStore.saveProgress(
                        episodeId = prevId,
                        positionMs = prevEp?.durationMs ?: 0L,
                        durationMs = prevEp?.durationMs ?: 0L,
                        completed = true,
                    )
                }
            }
            persistCurrentPosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                val p = player ?: return
                val id = p.currentMediaItem?.mediaId ?: return
                val dur = p.duration.takeIf { it > 0L } ?: 0L
                app.preferencesStore.saveProgress(id, dur, dur, completed = true)
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) {
                persistCurrentPosition()
            }
        }
    }

    private fun startProgressSaver() {
        progressSaverJob?.cancel()
        progressSaverJob = serviceScope.launch {
            while (isActive) {
                val p = player
                if (p != null && p.isPlaying) {
                    persistCurrentPosition()
                }
                delay(2000L)
            }
        }
    }

    private fun persistCurrentPosition() {
        val p = player ?: return
        val id = p.currentMediaItem?.mediaId ?: return
        val pos = p.currentPosition.coerceAtLeast(0L)
        val dur = p.duration.takeIf { it > 0L }
            ?: app.storyRepository.loadDemoSeries().episodes.find { it.id == id }?.durationMs
            ?: 0L
        if (dur > 0L) {
            app.preferencesStore.saveProgress(id, pos, dur)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = player
        // Keep playing in background if actively playing when app is swiped away!
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistCurrentPosition()
        progressSaverJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "aakhiri_station_playback"
        const val ACTION_SET_AUTO_ADVANCE = "com.aakhiristation.app.SET_AUTO_ADVANCE"
        const val ACTION_REWIND_10 = "com.aakhiristation.app.REWIND_10"
        const val ACTION_FORWARD_10 = "com.aakhiristation.app.FORWARD_10"
        const val EXTRA_ENABLED = "enabled"
    }
}
