package com.aakhiristation.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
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
import com.aakhiristation.app.data.formatDuration
import com.aakhiristation.app.ui.AppTab
import com.aakhiristation.app.ui.theme.StationColors

@Composable
fun PermanentBottomDock(
    selectedTab: AppTab,
    currentEpisode: Episode,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    showBannerAd: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeDuration = durationMs.takeIf { it > 0L } ?: currentEpisode.durationMs
    val progress = if (safeDuration > 0L) (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StationColors.SurfaceGlass)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = StationColors.BorderSubtle.copy(alpha = 0.7f), thickness = 1.dp)

        // Permanent 4-tab bottom navigation bar matching reference mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val icon = when (tab) {
                    AppTab.HOME -> if (isSelected) Icons.Rounded.Home else Icons.Outlined.Home
                    AppTab.LIBRARY -> if (isSelected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
                    AppTab.SAVED -> if (isSelected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
                    AppTab.SETTINGS -> if (isSelected) Icons.Rounded.Settings else Icons.Outlined.Settings
                }
                val tint = if (isSelected) StationColors.AccentCyan else StationColors.TextSecondary

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(23.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = if (isSelected) StationColors.AccentCoral else StationColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        // Sleek persistent mini-player strip matching the bottom of the mockup
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E1722))
                .clickable(onClick = onOpenNowPlaying),
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.TopCenter),
                color = StationColors.AccentCoral,
                trackColor = StationColors.BorderMuted,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = StationColors.AccentCyan,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isPlaying) {
                        "Playing: Part ${currentEpisode.partNumber}: ${currentEpisode.title}"
                    } else {
                        "Paused: Part ${currentEpisode.partNumber}: ${currentEpisode.title}"
                    },
                    color = StationColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "(${formatDuration(positionMs)})",
                    color = StationColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        if (showBannerAd) {
            BannerAdPlaceholder()
        }
    }
}
