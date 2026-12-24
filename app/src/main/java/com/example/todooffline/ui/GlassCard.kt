package com.example.todooffline.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.todooffline.ui.theme.DarkGlass
import com.example.todooffline.ui.theme.DarkGlassBorder

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    alpha: Float = 0.45f,
    elevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminanceCompat() < 0.4f
    val glassShape = shape

    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                DarkGlass.copy(alpha = (alpha + 0.25f).coerceAtMost(0.9f)),
                DarkGlass.copy(alpha = alpha + 0.1f),
                DarkGlass.copy(alpha = (alpha - 0.05f).coerceAtLeast(0.15f))
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (alpha + 0.18f).coerceAtMost(0.85f)),
                Color.White.copy(alpha = alpha),
                Color.White.copy(alpha = (alpha - 0.05f).coerceAtLeast(0.15f))
            )
        )
    }

    val borderBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                DarkGlassBorder.copy(alpha = 0.7f),
                DarkGlassBorder.copy(alpha = 0.25f),
                DarkGlassBorder.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.55f)
            )
        )
    }

    val baseModifier = modifier
        .clip(glassShape)
        .background(bgBrush)
        .border(
            width = 1.dp,
            brush = borderBrush,
            shape = glassShape
        )

    val finalModifier = if (onClick != null) {
        baseModifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else {
        baseModifier
    }

    Column(modifier = finalModifier, content = content)
}

private fun Color.luminanceCompat(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)

fun glassBorder(): BorderStroke = BorderStroke(
    width = 1.dp,
    brush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.8f),
            Color.White.copy(alpha = 0.3f)
        )
    )
)
