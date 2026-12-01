package com.dapskikir.placemusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors

/**
 * Frosted "liquid glass" surface. On the Liquid Glass theme it renders a
 * translucent vertical-gradient sheet with a hairline border; on Midnight it
 * collapses to a solid dark surface (cheap for low-end GPUs).
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 20,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalPlaceColors.current
    val shape = RoundedCornerShape(cornerRadius.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = if (colors.isGlass) {
                    Brush.verticalGradient(
                        listOf(colors.surfaceHigh, colors.surfaceVariant)
                    )
                } else {
                    Brush.verticalGradient(listOf(colors.surface, colors.surface))
                }
            )
            .then(
                if (colors.isGlass) {
                    Modifier.border(1.dp, colors.glassBorder, shape)
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        color = LocalPlaceColors.current.textPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(vertical = 32.dp)) {
        Text(
            text = text,
            color = LocalPlaceColors.current.textTertiary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun AccentDot(color: Color, selected: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                brush = if (selected) {
                    Brush.linearGradient(listOf(Color.White, Color.White))
                } else {
                    Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x33FFFFFF)))
                },
                shape = shape
            )
    )
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = LocalPlaceColors.current.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = LocalPlaceColors.current.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        trailing()
    }
}
