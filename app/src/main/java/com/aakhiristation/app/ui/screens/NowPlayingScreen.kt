package com.aakhiristation.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.aakhiristation.app.R
import com.aakhiristation.app.data.Episode
import com.aakhiristation.app.data.StorySeries
import com.aakhiristation.app.data.formatDuration
import com.aakhiristation.app.playback.PlaybackUiState
import com.aakhiristation.app.ui.components.CharacterAvatar
import com.aakhiristation.app.ui.components.InteractiveWaveform
import com.aakhiristation.app.ui.theme.StationColors

@Composable
fun NowPlayingScreen(
    series: StorySeries,
    episode: Episode,
    playbackState: PlaybackUiState,
    autoAdvance: Boolean,
    sleepRemainingSec: Long,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onRewind10: () -> Unit,
    onForward10: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleAutoAdvance: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSleepDialog by remember { mutableStateOf(false) }
    var showCastDialog by remember { mutableStateOf(false) }

    val safeDuration = playbackState.durationMs.takeIf { it > 0L } ?: episode.durationMs
    val progress = if (safeDuration > 0L) (playbackState.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StationColors.BackgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = StationColors.TextPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Now Playing",
                    color = StationColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Part ${episode.partNumber} / ${series.episodes.size}: ${episode.title}",
                    color = StationColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = if (playbackState.isPlaying) StationColors.AccentCyan else StationColors.TextSecondary,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(Modifier.height(18.dp))

        // Square atmospheric cover artwork with "आख़िरी स्टेशन" sign
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .aspectRatio(1f)
                .shadow(18.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, StationColors.BorderSubtle, RoundedCornerShape(22.dp)),
        ) {
            Image(
                painter = painterResource(R.drawable.cover_now_playing),
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "Part ${episode.partNumber}: ${episode.title}",
            color = StationColors.TextPrimary,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${series.title} • ${series.genre}",
            color = StationColors.TextSecondary,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(10.dp))

        val voicesText = episode.characterIds
            .mapNotNull { series.characters[it]?.label }
            .joinToString(", ")
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(StationColors.SurfacePill)
                .border(0.8.dp, StationColors.BorderSubtle, RoundedCornerShape(50))
                .clickable { showCastDialog = true }
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = "Voices: $voicesText",
                color = StationColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(20.dp))

        // Interactive waveform scrubber
        InteractiveWaveform(
            peaks = episode.waveform,
            progress = progress,
            height = 56.dp,
            showThumb = true,
            onSeek = onSeek,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(playbackState.positionMs),
                color = StationColors.TextSecondary,
                fontSize = 12.sp,
            )
            Text(
                text = formatDuration(safeDuration),
                color = StationColors.TextSecondary,
                fontSize = 12.sp,
            )
        }

        Spacer(Modifier.height(18.dp))

        // Transport Controls Row matching right phone of mockup
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playbackState.shuffleEnabled) StationColors.AccentCyan else StationColors.TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onSkipPrev) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous Part",
                    tint = StationColors.TextPrimary,
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = onRewind10) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = "Back 10s",
                        tint = StationColors.TextPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Signature cyan-to-coral gradient Play/Pause button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(68.dp)
                    .shadow(16.dp, CircleShape, ambientColor = StationColors.AccentCoral.copy(alpha = 0.5f))
                    .clip(CircleShape)
                    .background(StationColors.PlayButtonGradient)
                    .clickable(onClick = onTogglePlayPause),
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF0E1823),
                    modifier = Modifier.size(38.dp),
                )
            }

            IconButton(onClick = onForward10) {
                Icon(
                    imageVector = Icons.Rounded.Forward10,
                    contentDescription = "Forward 10s",
                    tint = StationColors.TextPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
            IconButton(onClick = onSkipNext) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next Part",
                    tint = StationColors.TextPrimary,
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = onCycleRepeat) {
                val repIcon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                }
                val repActive = playbackState.repeatMode != Player.REPEAT_MODE_OFF
                Icon(
                    imageVector = repIcon,
                    contentDescription = "Repeat Mode",
                    tint = if (repActive) StationColors.AccentCoral else StationColors.TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Bottom control chips row: Sleep Timer, Speed, Cast, Background Play
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val sleepLabel = if (sleepRemainingSec > 0L) {
                "${(sleepRemainingSec / 60)}:${String.format("%02d", sleepRemainingSec % 60)}"
            } else {
                "Sleep Timer"
            }
            ActionPill(
                label = sleepLabel,
                active = sleepRemainingSec > 0L,
                onClick = { showSleepDialog = true },
            )
            ActionPill(
                label = "Speed (${String.format("%.2gx", playbackState.playbackSpeed)})",
                active = playbackState.playbackSpeed != 1.0f,
                onClick = onCycleSpeed,
            )
            ActionPill(
                label = "Cast",
                active = false,
                onClick = { showCastDialog = true },
            )
            Box {
                ActionPill(
                    label = if (autoAdvance) "Auto-Play: ON" else "Auto-Play: OFF",
                    active = autoAdvance,
                    onClick = onToggleAutoAdvance,
                )
                if (autoAdvance) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = (-1).dp, y = (-2).dp)
                            .clip(CircleShape)
                            .background(StationColors.AccentCoral)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(StationColors.SurfaceCard)
                .border(0.8.dp, StationColors.BorderMuted, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = "Audio: Authentic Indian Neural Voices & Auto-Ducked SFX",
                color = StationColors.TextSecondary,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = StationColors.SurfaceCardElevated,
            title = { Text("Sleep Timer", color = StationColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "Off", 5 to "5 minutes", 10 to "10 minutes", 15 to "15 minutes", 30 to "30 minutes").forEach { (mins, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StationColors.SurfacePill)
                                .clickable {
                                    onSetSleepTimer(mins)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(label, color = StationColors.TextPrimary, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("Close", color = StationColors.AccentCyan)
                }
            },
        )
    }

    if (showCastDialog) {
        AlertDialog(
            onDismissRequest = { showCastDialog = false },
            containerColor = StationColors.SurfaceCardElevated,
            title = {
                Text("Cast & Scene Preview", color = StationColors.TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(episode.summary, color = StationColors.TextSecondary, fontSize = 12.5.sp)
                    episode.characterIds.forEach { cid ->
                        val info = series.characters[cid] ?: return@forEach
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CharacterAvatar(cid, info.colorHex, size = 30.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(info.displayName, color = StationColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(info.role, color = StationColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    if (episode.previewLines.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Opening Dialogues", color = StationColors.AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        episode.previewLines.forEach { line ->
                            val speaker = series.characters[line.characterId]?.displayName ?: line.characterId
                            Text(
                                text = "$speaker: \"${line.text}\"",
                                color = StationColors.TextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCastDialog = false }) {
                    Text("Done", color = StationColors.AccentCyan)
                }
            },
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) StationColors.AccentCyan.copy(alpha = 0.16f) else StationColors.SurfacePill)
            .border(
                0.8.dp,
                if (active) StationColors.AccentCyan.copy(alpha = 0.6f) else StationColors.BorderSubtle,
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (active) StationColors.TextPrimary else StationColors.TextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
