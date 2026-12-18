package com.example.todofromimage.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todofromimage.theme.Palette

@Composable
fun TopBar(
    title: String?,
    palette: Palette,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.onBg)
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    color = palette.onBg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
            }
        }
        if (onSettings != null) {
            IconButton(onClick = onSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.onBg)
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, palette: Palette) {
    Text(
        text = text,
        color = palette.onBg,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
fun EmojiTile(emoji: String, palette: Palette, size: Int = 44) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceAlt),
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = (size * 0.42).sp)
    }
}

@Composable
fun PriorityDot(priority: Int, palette: Palette, label: Boolean = true) {
    val color = when (priority) {
        1 -> palette.primary
        2 -> palette.secondary
        else -> palette.tertiary
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        if (label) {
            Text(
                text = when (priority) {
                    1 -> "First priority"
                    2 -> "Second priority"
                    else -> "Third priority"
                },
                color = palette.onBg.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
        }
    }
}