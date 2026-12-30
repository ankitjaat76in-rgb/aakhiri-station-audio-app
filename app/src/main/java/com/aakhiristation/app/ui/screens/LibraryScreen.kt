package com.aakhiristation.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aakhiristation.app.data.Episode
import com.aakhiristation.app.data.EpisodeProgress
import com.aakhiristation.app.data.StorySeries
import com.aakhiristation.app.data.formatDuration
import com.aakhiristation.app.ui.components.NativeAdCardPlaceholder
import com.aakhiristation.app.ui.theme.StationColors

@Composable
fun LibraryScreen(
    series: StorySeries,
    progressMap: Map<String, EpisodeProgress>,
    lastEpisodeId: String,
    showNativeAd: Boolean,
    onResumeEpisode: (Episode) -> Unit,
    onRestartEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val completedCount = series.episodes.count { progressMap[it.id]?.completed == true }
    val continueEp = series.episodes.find { it.id == lastEpisodeId } ?: series.episodes.first()
    val historyEpisodes = series.episodes
        .filter { progressMap.containsKey(it.id) }
        .sortedByDescending { progressMap[it.id]?.lastPlayedAt ?: 0L }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Library & History",
                color = StationColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$completedCount / ${series.episodes.size} parts completed • Saved locally on device",
                color = StationColors.TextSecondary,
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.height(14.dp))

            // Continue Listening Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StationColors.SurfaceCardElevated)
                    .border(1.dp, StationColors.AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable { onResumeEpisode(continueEp) }
                    .padding(16.dp),
            ) {
                Text(
                    text = "CONTINUE LISTENING",
                    color = StationColors.AccentCyan,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Part ${continueEp.partNumber}: ${continueEp.title}",
                            color = StationColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        val prog = progressMap[continueEp.id]
                        Text(
                            text = if (prog != null && prog.positionMs > 0L) {
                                "Resume from ${formatDuration(prog.positionMs)} / ${formatDuration(continueEp.durationMs)}"
                            } else {
                                "Tap to start • ${formatDuration(continueEp.durationMs)}"
                            },
                            color = StationColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(StationColors.PlayButtonGradient),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume",
                            tint = Color(0xFF0E1823),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progressMap[continueEp.id]?.fraction ?: 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = StationColors.AccentCoral,
                    trackColor = StationColors.BorderSubtle,
                )
            }
        }

        if (showNativeAd) {
            item { NativeAdCardPlaceholder() }
        }

        item {
            Text(
                text = "Listening History",
                color = StationColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (historyEpisodes.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StationColors.SurfaceCard)
                        .border(1.dp, StationColors.BorderMuted, RoundedCornerShape(14.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = StationColors.TextTertiary,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "No playback history yet",
                        color = StationColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Your exact resume position is saved automatically offline.",
                        color = StationColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        } else {
            items(historyEpisodes, key = { it.id }) { ep ->
                val prog = progressMap[ep.id]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StationColors.SurfaceCard)
                        .border(1.dp, StationColors.BorderMuted, RoundedCornerShape(14.dp))
                        .clickable { onResumeEpisode(ep) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Part ${ep.partNumber}: ${ep.title}",
                                color = StationColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (prog?.completed == true) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Done",
                                    tint = StationColors.AccentCyan,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { if (prog?.completed == true) 1f else prog?.fraction ?: 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (prog?.completed == true) StationColors.AccentCyan else StationColors.AccentCoral,
                            trackColor = StationColors.BorderSubtle,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (prog?.completed == true) {
                                "Completed • ${formatDuration(ep.durationMs)}"
                            } else {
                                "${formatDuration(prog?.positionMs ?: 0L)} / ${formatDuration(ep.durationMs)}"
                            },
                            color = StationColors.TextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(onClick = { onRestartEpisode(ep) }) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Restart",
                            tint = StationColors.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
