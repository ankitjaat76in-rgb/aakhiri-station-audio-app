package com.aakhiristation.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aakhiristation.app.ui.theme.StationColors

@Composable
fun SettingsScreen(
    autoAdvance: Boolean,
    showAdSlots: Boolean,
    playbackSpeed: Float,
    sleepRemainingSec: Long,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onToggleAdSlots: (Boolean) -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Settings",
                color = StationColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Playback, offline storage & audio engine",
                color = StationColors.TextSecondary,
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.height(6.dp))
        }

        item {
            SettingsToggleRow(
                icon = Icons.Rounded.SkipNext,
                title = "Auto-Advance Episodes",
                subtitle = "Automatically play the next part even with screen locked",
                checked = autoAdvance,
                onCheckedChange = onToggleAutoAdvance,
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Speed,
                title = "Playback Speed",
                subtitle = "Adjust narration speed smoothly",
                trailingText = String.format("%.2gx", playbackSpeed),
                onClick = onCycleSpeed,
            )
        }

        item {
            val sleepText = if (sleepRemainingSec > 0L) {
                "${sleepRemainingSec / 60}m left"
            } else {
                "Off"
            }
            SettingsActionRow(
                icon = Icons.Rounded.Timer,
                title = "Sleep Timer",
                subtitle = "Tap to cycle Off → 5m → 15m → 30m",
                trailingText = sleepText,
                onClick = onCycleSleepTimer,
            )
        }

        item {
            SettingsToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Show Monetization Placeholders",
                subtitle = "Non-intrusive bottom banner & native card slots",
                checked = showAdSlots,
                onCheckedChange = onToggleAdSlots,
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StationColors.SurfaceCard)
                    .border(1.dp, StationColors.BorderMuted, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = StationColors.AccentCyan,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Voice & SFX Engine",
                        color = StationColors.TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "• Pre-generated Indian Neural Voices (hi-IN-MadhurNeural & hi-IN-SwaraNeural)\n" +
                        "• Voice-first FFmpeg sidechain auto-ducking (Voice 100% / SFX & BGM 20–30%)\n" +
                        "• Zero server cost • Offline bundled assets/audio/*.mp3\n" +
                        "• Modular override folder ready for ElevenLabs / Sarvam / Cartesia",
                    color = StationColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.DeleteOutline,
                title = "Clear Listening History",
                subtitle = "Reset saved resume timestamps for all 10 parts",
                trailingText = "Reset",
                trailingColor = StationColors.AccentCoral,
                onClick = onClearHistory,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StationColors.SurfaceCard)
            .border(1.dp, StationColors.BorderMuted, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = StationColors.AccentCyan)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = StationColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = StationColors.TextSecondary, fontSize = 11.5.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0E1823),
                checkedTrackColor = StationColors.AccentCyan,
                uncheckedThumbColor = StationColors.TextSecondary,
                uncheckedTrackColor = StationColors.SurfacePill,
            ),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String,
    trailingColor: Color = StationColors.AccentCyan,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StationColors.SurfaceCard)
            .border(1.dp, StationColors.BorderMuted, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = trailingColor)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = StationColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = StationColors.TextSecondary, fontSize = 11.5.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = trailingText,
            color = trailingColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
