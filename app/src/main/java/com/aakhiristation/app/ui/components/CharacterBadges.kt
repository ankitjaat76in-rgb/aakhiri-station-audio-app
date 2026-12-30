package com.aakhiristation.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aakhiristation.app.data.CharacterInfo
import com.aakhiristation.app.ui.theme.StationColors

fun parseHexColor(hex: String, fallback: Color = StationColors.AccentCyan): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

fun characterIcon(id: String): ImageVector = when (id) {
    "narrator" -> Icons.Rounded.RecordVoiceOver
    "aarav" -> Icons.Rounded.Person
    "meera" -> Icons.Rounded.GraphicEq
    "station_master" -> Icons.Rounded.Elderly
    "announcement" -> Icons.Rounded.Campaign
    "raghav" -> Icons.Rounded.Visibility
    else -> Icons.Rounded.Person
}

@Composable
fun CharacterAvatar(
    characterId: String,
    colorHex: String,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier,
) {
    val accent = parseHexColor(colorHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.22f))
            .border(1.4.dp, StationColors.SurfaceCard, CircleShape),
    ) {
        Icon(
            imageVector = characterIcon(characterId),
            contentDescription = characterId,
            tint = accent,
            modifier = Modifier.size(size * 0.60f),
        )
    }
}

@Composable
fun OverlappingCharacterRow(
    characterIds: List<String>,
    characters: Map<String, CharacterInfo>,
    avatarSize: Dp = 24.dp,
    maxVisible: Int = 4,
    modifier: Modifier = Modifier,
) {
    val visible = characterIds.take(maxVisible)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier,
    ) {
        visible.forEachIndexed { idx, id ->
            val colorHex = characters[id]?.colorHex ?: "#69C9D0"
            CharacterAvatar(
                characterId = id,
                colorHex = colorHex,
                size = avatarSize,
                modifier = if (idx > 0) Modifier.offset(x = (-7 * idx).dp) else Modifier,
            )
        }
    }
}
