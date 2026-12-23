package com.beatmygames.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.dashboardBrush

@Composable
fun DashboardBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(dashboardBrush())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x554FD2E8),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

fun Modifier.tileBorder(selected: Boolean, hovered: Boolean = false): Modifier {
    val color = when {
        selected -> ShelfColors.xbox
        hovered -> ShelfColors.aero.copy(alpha = 0.85f)
        else -> ShelfColors.line
    }
    val width = if (selected || hovered) 2.dp else 1.dp
    return this
        .clip(RoundedCornerShape(10.dp))
        .border(width, color, RoundedCornerShape(10.dp))
}
