package com.aakhiristation.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aakhiristation.app.R
import com.aakhiristation.app.data.Episode
import com.aakhiristation.app.data.EpisodeProgress
import com.aakhiristation.app.data.StorySeries
import com.aakhiristation.app.data.formatDuration
import com.aakhiristation.app.data.formatShortTotal
import com.aakhiristation.app.playback.PlaybackUiState
import com.aakhiristation.app.ui.components.InteractiveWaveform
import com.aakhiristation.app.ui.components.MiniDecorativeWaveform
import com.aakhiristation.app.ui.components.OverlappingCharacterRow
import com.aakhiristation.app.ui.theme.StationColors

@Composable
fun HomeScreen(
    series: StorySeries,
    playbackState: PlaybackUiState,
    progressMap: Map<String, EpisodeProgress>,
    savedIds: Set<String>,
    onPlayAll: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSeekCurrent: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header row: Demo 1: Aakhiri Station + DEMO 1 pill badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = series.title,
                        color = StationColors.TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${series.episodes.size} Parts • ${formatShortTotal(series.totalDurationMs)} • ${series.genre}",
                        color = StationColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(StationColors.BadgeCrimson, StationColors.BadgeCrimsonBright)
                            )
                        )
                        .border(1.dp, Color(0xFFFF8F8F).copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "DEMO 1",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // Cinematic banner artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, StationColors.BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Image(
                    painter = painterResource(R.drawable.cover_home_banner),
                    contentDescription = series.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Soft vignette fade into card tone
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0x880D1622)),
                                startY = 180f,
                            )
                        )
                )
            }

            Spacer(Modifier.height(12.dp))

            // Title + Rating row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Aakhiri Station (${series.hindiTitle})",
                    color = StationColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = StationColors.AccentAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${series.rating}",
                        color = StationColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = StationColors.AccentAmber,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "(${series.listeners})",
                        color = StationColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

            // Feature pill tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                series.tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(StationColors.SurfacePill)
                            .border(0.8.dp, StationColors.BorderSubtle, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = tag,
                            color = StationColors.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Prominent Play All card with cyan-coral glowing border matching mockup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = StationColors.AccentCoral.copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF1D2C3A), Color(0xFF282026))
                        )
                    )
                    .border(1.4.dp, StationColors.AccentGradient, RoundedCornerShape(16.dp))
                    .clickable(onClick = onPlayAll)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(StationColors.PlayButtonGradient),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play All",
                            tint = Color(0xFF0E1823),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Play All • Part 1 to ${series.episodes.size}",
                            color = StationColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Background Play & Auto-Advance Enabled",
                            color = StationColors.TextSecondary,
                            fontSize = 11.5.sp,
                        )
                    }
                    MiniDecorativeWaveform(
                        modifier = Modifier
                            .width(56.dp)
                            .height(26.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
        }

        // 10-Part vertical episode playlist
        items(series.episodes, key = { it.id }) { episode ->
            val isCurrent = episode.id == playbackState.currentEpisodeId
            val isPlayingThis = isCurrent && playbackState.isPlaying
            val epProgress = progressMap[episode.id]
            val liveFrac = when {
                isCurrent && playbackState.durationMs > 0L ->
                    (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                else -> epProgress?.fraction ?: 0f
            }

            EpisodeRowCard(
                episode = episode,
                series = series,
                isCurrent = isCurrent,
                isPlaying = isPlayingThis,
                isCompleted = epProgress?.completed == true,
                isSaved = savedIds.contains(episode.id),
                progressFraction = liveFrac,
                onClick = { onPlayEpisode(episode) },
                onToggleBookmark = { onToggleBookmark(episode.id) },
                onSeek = { frac -> if (isCurrent) onSeekCurrent(frac) else onPlayEpisode(episode) },
            )
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: Episode,
    series: StorySeries,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isCompleted: Boolean,
    isSaved: Boolean,
    progressFraction: Float,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSeek: (Float) -> Unit,
) {
    val bgBrush = if (isCurrent) {
        Brush.verticalGradient(listOf(Color(0xFF1D2D3D), Color(0xFF18222F)))
    } else {
        Brush.verticalGradient(listOf(StationColors.SurfaceCard, StationColors.SurfaceCard))
    }
    val borderColor = if (isCurrent) StationColors.AccentCyan.copy(alpha = 0.55f) else StationColors.BorderMuted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = if (isCurrent) 12.dp else 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (isCurrent) StationColors.AccentCyan else StationColors.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Part ${episode.partNumber}: ${episode.title}",
                color = if (isCurrent) StationColors.TextPrimary else StationColors.TextPrimary.copy(alpha = 0.90f),
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = " • ${formatDuration(episode.durationMs)}",
                color = StationColors.TextSecondary,
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.weight(1f))
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Completed",
                    tint = StationColors.AccentCyan,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(end = 2.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save episode",
                    tint = if (isSaved) StationColors.AccentCoral else StationColors.TextTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        AnimatedVisibility(visible = isCurrent) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                InteractiveWaveform(
                    peaks = episode.waveform,
                    progress = progressFraction,
                    height = 30.dp,
                    showThumb = false,
                    onSeek = onSeek,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OverlappingCharacterRow(
                        characterIds = episode.characterIds,
                        characters = series.characters,
                        avatarSize = 24.dp,
                        maxVisible = 4,
                    )
                    val castNames = episode.characterIds.mapNotNull { series.characters[it]?.displayName }.joinToString(", ")
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(StationColors.SurfacePill)
                            .border(0.7.dp, StationColors.BorderSubtle, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = castNames,
                            color = StationColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
