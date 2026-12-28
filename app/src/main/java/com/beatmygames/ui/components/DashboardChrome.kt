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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.beatmygames.ui.theme.LocalAppBackground
import com.beatmygames.ui.theme.LocalShelfPalette
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.dashboardBrush

@Composable
fun DashboardBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val background = LocalAppBackground.current
    val palette = LocalShelfPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(dashboardBrush())
    ) {
        if (background != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(background)
                    .memoryCacheKey("${background.absolutePath}:${background.lastModified()}")
                    .diskCacheKey("${background.absolutePath}:${background.lastModified()}")
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.ink.copy(alpha = if (palette.dark) 0.62f else 0.48f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.glow,
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

@Composable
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
