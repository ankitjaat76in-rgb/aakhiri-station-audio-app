package com.aakhiristation.app.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val connected: Boolean = false,
    val currentEpisodeId: String = "part_01",
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
)

class PlaybackManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, AudioPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(listener)
                    syncFromPlayer(mc)
                    startTicker()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun release() {
        tickerJob?.cancel()
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                controller?.let { mc ->
                    if (mc.isPlaying) {
                        syncFromPlayer(mc)
                    }
                }
                delay(250L)
            }
        }
    }

    private fun syncFromPlayer(p: Player) {
        _state.value = PlaybackUiState(
            connected = true,
            currentEpisodeId = p.currentMediaItem?.mediaId ?: _state.value.currentEpisodeId,
            currentIndex = p.currentMediaItemIndex.coerceAtLeast(0),
            isPlaying = p.isPlaying,
            isBuffering = p.playbackState == Player.STATE_BUFFERING,
            positionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = p.duration.takeIf { it > 0L } ?: _state.value.durationMs,
            playbackSpeed = p.playbackParameters.speed,
            shuffleEnabled = p.shuffleModeEnabled,
            repeatMode = p.repeatMode,
        )
    }

    fun playEpisode(index: Int, startPositionMs: Long = 0L) {
        val mc = controller ?: return
        val safeIdx = index.coerceIn(0, (mc.mediaItemCount - 1).coerceAtLeast(0))
        mc.seekTo(safeIdx, startPositionMs.coerceAtLeast(0L))
        mc.playWhenReady = true
        mc.prepare()
        mc.play()
        syncFromPlayer(mc)
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_ENDED) {
                mc.seekTo(0, 0L)
            }
            mc.prepare()
            mc.play()
        }
        syncFromPlayer(mc)
    }

    fun pause() {
        controller?.pause()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val dur = mc.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        mc.seekTo(positionMs.coerceIn(0L, dur))
        syncFromPlayer(mc)
    }

    fun seekBy(deltaMs: Long) {
        val mc = controller ?: return
        val target = (mc.currentPosition + deltaMs).coerceAtLeast(0L)
        val dur = mc.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        mc.seekTo(target.coerceAtMost(dur))
        syncFromPlayer(mc)
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            mc.play()
        } else {
            mc.seekTo(0, 0L)
            mc.play()
        }
        syncFromPlayer(mc)
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 4000L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
            mc.play()
        } else {
            mc.seekTo(0L)
        }
        syncFromPlayer(mc)
    }

    fun setSpeed(speed: Float) {
        val mc = controller ?: return
        mc.setPlaybackSpeed(speed)
        syncFromPlayer(mc)
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncFromPlayer(mc)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromPlayer(mc)
    }

    fun setAutoAdvance(enabled: Boolean) {
        val mc = controller ?: return
        val cmd = SessionCommand(AudioPlaybackService.ACTION_SET_AUTO_ADVANCE, Bundle.EMPTY)
        val args = Bundle().apply { putBoolean(AudioPlaybackService.EXTRA_ENABLED, enabled) }
        mc.sendCustomCommand(cmd, args)
    }
}
