package com.aakhiristation.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.aakhiristation.app.ui.AppTab
import com.aakhiristation.app.ui.MainViewModel
import com.aakhiristation.app.ui.components.PermanentBottomDock
import com.aakhiristation.app.ui.screens.HomeScreen
import com.aakhiristation.app.ui.screens.LibraryScreen
import com.aakhiristation.app.ui.screens.NowPlayingScreen
import com.aakhiristation.app.ui.screens.SavedScreen
import com.aakhiristation.app.ui.screens.SettingsScreen
import com.aakhiristation.app.ui.theme.AakhiriStationTheme
import com.aakhiristation.app.ui.theme.StationColors

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Media3 playback works regardless; notification shows if granted */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        setContent {
            AakhiriStationTheme {
                AakhiriStationAppRoot(viewModel = viewModel)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun AakhiriStationAppRoot(viewModel: MainViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val showNowPlaying by viewModel.showNowPlaying.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    val savedIds by viewModel.savedEpisodeIds.collectAsState()
    val autoAdvance by viewModel.autoAdvance.collectAsState()
    val showAdSlots by viewModel.showAdSlots.collectAsState()
    val lastEpisodeId by viewModel.lastEpisodeId.collectAsState()
    val sleepRemainingSec by viewModel.sleepRemainingSec.collectAsState()

    val currentEpisode = viewModel.currentEpisode(playbackState)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StationColors.BackgroundBrush),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    AppTab.HOME -> HomeScreen(
                        series = viewModel.series,
                        playbackState = playbackState,
                        progressMap = progressMap,
                        savedIds = savedIds,
                        onPlayAll = viewModel::playAllFromStart,
                        onPlayEpisode = { viewModel.playEpisode(it, openPlayer = true) },
                        onToggleBookmark = viewModel::toggleSaved,
                        onSeekCurrent = { frac ->
                            val dur = playbackState.durationMs.takeIf { it > 0L } ?: currentEpisode.durationMs
                            viewModel.playbackManager.seekTo((dur * frac).toLong())
                        },
                    )
                    AppTab.LIBRARY -> LibraryScreen(
                        series = viewModel.series,
                        progressMap = progressMap,
                        lastEpisodeId = lastEpisodeId,
                        showNativeAd = showAdSlots,
                        onResumeEpisode = { viewModel.playEpisode(it, openPlayer = true) },
                        onRestartEpisode = { viewModel.restartEpisode(it) },
                    )
                    AppTab.SAVED -> SavedScreen(
                        series = viewModel.series,
                        savedIds = savedIds,
                        onPlayEpisode = { viewModel.playEpisode(it, openPlayer = true) },
                        onRemoveSaved = viewModel::toggleSaved,
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        autoAdvance = autoAdvance,
                        showAdSlots = showAdSlots,
                        playbackSpeed = playbackState.playbackSpeed,
                        sleepRemainingSec = sleepRemainingSec,
                        onToggleAutoAdvance = viewModel::setAutoAdvance,
                        onToggleAdSlots = viewModel::setShowAdSlots,
                        onCycleSpeed = viewModel::cycleSpeed,
                        onCycleSleepTimer = {
                            val next = when {
                                sleepRemainingSec == 0L -> 5
                                sleepRemainingSec <= 5 * 60L -> 15
                                sleepRemainingSec <= 15 * 60L -> 30
                                else -> null
                            }
                            viewModel.setSleepTimer(next)
                        },
                        onClearHistory = viewModel::clearHistory,
                    )
                }
            }

            PermanentBottomDock(
                selectedTab = selectedTab,
                currentEpisode = currentEpisode,
                isPlaying = playbackState.isPlaying,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                showBannerAd = showAdSlots,
                onSelectTab = viewModel::selectTab,
                onOpenNowPlaying = viewModel::openNowPlaying,
                onTogglePlayPause = viewModel::togglePlayPause,
            )
        }

        AnimatedVisibility(
            visible = showNowPlaying,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        ) {
            NowPlayingScreen(
                series = viewModel.series,
                episode = currentEpisode,
                playbackState = playbackState,
                autoAdvance = autoAdvance,
                sleepRemainingSec = sleepRemainingSec,
                onBack = viewModel::closeNowPlaying,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipPrev = viewModel.playbackManager::skipPrevious,
                onSkipNext = viewModel.playbackManager::skipNext,
                onRewind10 = { viewModel.playbackManager.seekBy(-10_000L) },
                onForward10 = { viewModel.playbackManager.seekBy(10_000L) },
                onSeek = { frac ->
                    val dur = playbackState.durationMs.takeIf { it > 0L } ?: currentEpisode.durationMs
                    viewModel.playbackManager.seekTo((dur * frac).toLong())
                },
                onToggleShuffle = viewModel.playbackManager::toggleShuffle,
                onCycleRepeat = viewModel.playbackManager::cycleRepeatMode,
                onCycleSpeed = viewModel::cycleSpeed,
                onToggleAutoAdvance = { viewModel.setAutoAdvance(!autoAdvance) },
                onSetSleepTimer = viewModel::setSleepTimer,
            )
        }
    }
}
