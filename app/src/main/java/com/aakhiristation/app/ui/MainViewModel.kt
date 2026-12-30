package com.aakhiristation.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aakhiristation.app.AudioStoryApplication
import com.aakhiristation.app.data.Episode
import com.aakhiristation.app.data.EpisodeProgress
import com.aakhiristation.app.data.StorySeries
import com.aakhiristation.app.playback.PlaybackManager
import com.aakhiristation.app.playback.PlaybackUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    SAVED("Saved"),
    SETTINGS("Settings"),
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AudioStoryApplication
    private val prefs = app.preferencesStore
    val series: StorySeries = app.storyRepository.loadDemoSeries()

    val playbackManager = PlaybackManager(application)
    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state

    val progressMap: StateFlow<Map<String, EpisodeProgress>> = prefs.progressMap
    val savedEpisodeIds: StateFlow<Set<String>> = prefs.savedEpisodeIds
    val autoAdvance: StateFlow<Boolean> = prefs.autoAdvance
    val showAdSlots: StateFlow<Boolean> = prefs.showAdSlots
    val lastEpisodeId: StateFlow<String> = prefs.lastEpisodeId

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _showNowPlaying = MutableStateFlow(false)
    val showNowPlaying: StateFlow<Boolean> = _showNowPlaying.asStateFlow()

    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()

    private val _sleepRemainingSec = MutableStateFlow(0L)
    val sleepRemainingSec: StateFlow<Long> = _sleepRemainingSec.asStateFlow()

    private var sleepJob: Job? = null

    init {
        playbackManager.connect()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openNowPlaying() {
        _showNowPlaying.value = true
    }

    fun closeNowPlaying() {
        _showNowPlaying.value = false
    }

    fun currentEpisode(state: PlaybackUiState): Episode {
        return series.episodes.find { it.id == state.currentEpisodeId }
            ?: series.episodes.find { it.id == lastEpisodeId.value }
            ?: series.episodes.first()
    }

    fun playAllFromStart() {
        val resumeId = lastEpisodeId.value
        val resumeEpIdx = series.episodes.indexOfFirst { it.id == resumeId }.takeIf { it >= 0 } ?: 0
        val resumeEp = series.episodes[resumeEpIdx]
        val resumePos = prefs.getResumePosition(resumeEp.id)
        val hasProgress = resumePos > 3000L
        if (hasProgress) {
            playbackManager.playEpisode(resumeEpIdx, resumePos)
        } else {
            playbackManager.playEpisode(0, 0L)
        }
        _showNowPlaying.value = true
    }

    fun playEpisode(episode: Episode, openPlayer: Boolean = true) {
        val idx = series.episodes.indexOfFirst { it.id == episode.id }.takeIf { it >= 0 } ?: 0
        val currentState = playbackState.value
        if (currentState.currentEpisodeId == episode.id && currentState.isPlaying) {
            if (openPlayer) _showNowPlaying.value = true
            return
        }
        val resumePos = prefs.getResumePosition(episode.id)
        playbackManager.playEpisode(idx, resumePos)
        if (openPlayer) _showNowPlaying.value = true
    }

    fun restartEpisode(episode: Episode) {
        val idx = series.episodes.indexOfFirst { it.id == episode.id }.takeIf { it >= 0 } ?: 0
        playbackManager.playEpisode(idx, 0L)
        _showNowPlaying.value = true
    }

    fun togglePlayPause() {
        val st = playbackState.value
        if (!st.connected) return
        if (!st.isPlaying && st.positionMs == 0L) {
            val ep = currentEpisode(st)
            val idx = series.episodes.indexOfFirst { it.id == ep.id }.coerceAtLeast(0)
            val resume = prefs.getResumePosition(ep.id)
            playbackManager.playEpisode(idx, resume)
        } else {
            playbackManager.togglePlayPause()
        }
    }

    fun toggleSaved(episodeId: String) {
        prefs.toggleSaved(episodeId)
    }

    fun setAutoAdvance(enabled: Boolean) {
        prefs.setAutoAdvance(enabled)
        playbackManager.setAutoAdvance(enabled)
    }

    fun setShowAdSlots(enabled: Boolean) {
        prefs.setShowAdSlots(enabled)
    }

    fun clearHistory() {
        prefs.clearAllHistory()
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        _sleepTimerMinutes.value = minutes
        if (minutes == null || minutes <= 0) {
            _sleepRemainingSec.value = 0L
            return
        }
        _sleepRemainingSec.value = minutes * 60L
        sleepJob = viewModelScope.launch {
            while (_sleepRemainingSec.value > 0L) {
                delay(1000L)
                _sleepRemainingSec.value = (_sleepRemainingSec.value - 1L).coerceAtLeast(0L)
            }
            playbackManager.pause()
            _sleepTimerMinutes.value = null
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        val cur = playbackState.value.playbackSpeed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        playbackManager.setSpeed(next)
    }

    override fun onCleared() {
        sleepJob?.cancel()
        playbackManager.release()
        super.onCleared()
    }
}
