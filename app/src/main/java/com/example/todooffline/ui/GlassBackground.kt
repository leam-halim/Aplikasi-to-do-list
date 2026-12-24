package com.example.todooffline.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.todooffline.ui.theme.DarkBg
import com.example.todooffline.ui.theme.DarkSurfaceHigh
import com.example.todooffline.ui.theme.GreenAccent
import com.example.todooffline.ui.theme.GreenBg
import com.example.todooffline.ui.theme.GreenDeep

@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val isDark = MaterialTheme.colorScheme.background.luminanceCompat() < 0.4f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF041A1B),
                            DarkBg,
                            Color(0xFF0A2E28),
                            Color(0xFF062220)
                        )
                    } else {
                        listOf(
                            Color(0xFFE8F6EC),
                            GreenBg,
                            Color(0xFFCFEAD8),
                            Color(0xFFE2F3E7)
                        )
                    }
                )
            )
    ) {
        Blobs(isDark = isDark)

        if (!isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x66FFFFFF),
                                Color(0x33FFFFFF),
                                Color(0x4DFFFFFF)
                            )
                        )
                    )
            )
        }

        content()
    }
}

private fun Color.luminanceCompat(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)

@Composable
private fun BoxScope.Blobs(isDark: Boolean) {
    if (isDark) {
        Blob(
            size = 320.dp,
            colors = listOf(GreenAccent.copy(alpha = 0.12f), DarkSurfaceHigh.copy(alpha = 0.4f)),
            alignment = Alignment.TopStart,
            offsetX = (-90).dp,
            offsetY = 60.dp
        )
        Blob(
            size = 260.dp,
            colors = listOf(Color(0x338EB69B), Color(0x440B2B26)),
            alignment = Alignment.TopEnd,
            offsetX = 70.dp,
            offsetY = (-40).dp
        )
        Blob(
            size = 380.dp,
            colors = listOf(Color(0x29051F20), GreenAccent.copy(alpha = 0.1f)),
            alignment = Alignment.BottomEnd,
            offsetX = 100.dp,
            offsetY = 140.dp
        )
        Blob(
            size = 220.dp,
            colors = listOf(Color(0x338EB69B), Color(0x44163832)),
            alignment = Alignment.BottomStart,
            offsetX = (-50).dp,
            offsetY = 240.dp
        )
    } else {
        Blob(
            size = 320.dp,
            colors = listOf(GreenAccent.copy(alpha = 0.35f), GreenDeep.copy(alpha = 0.2f)),
            alignment = Alignment.TopStart,
            offsetX = (-90).dp,
            offsetY = 60.dp
        )
        Blob(
            size = 260.dp,
            colors = listOf(Color(0x668EB69B), Color(0x99DAF1DE)),
            alignment = Alignment.TopEnd,
            offsetX = 70.dp,
            offsetY = (-40).dp
        )
        Blob(
            size = 380.dp,
            colors = listOf(GreenDeep.copy(alpha = 0.18f), GreenAccent.copy(alpha = 0.28f)),
            alignment = Alignment.BottomEnd,
            offsetX = 100.dp,
            offsetY = 140.dp
        )
        Blob(
            size = 220.dp,
            colors = listOf(Color(0x808EB69B), Color(0xB3DAF1DE)),
            alignment = Alignment.BottomStart,
            offsetX = (-50).dp,
            offsetY = 240.dp
        )
        Blob(
            size = 180.dp,
            colors = listOf(Color(0x80FFFFFF), Color(0x80DAF1DE)),
            alignment = Alignment.Center,
            offsetX = 40.dp,
            offsetY = (-80).dp
        )
    }
}

@Composable
private fun BoxScope.Blob(
    size: Dp,
    colors: List<Color>,
    alignment: Alignment,
    offsetX: androidx.compose.ui.unit.Dp,
    offsetY: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .align(alignment)
            .offset(x = offsetX, y = offsetY)
            .size(size)
            .background(
                brush = Brush.radialGradient(colors),
                shape = CircleShape
            )
    )
}
