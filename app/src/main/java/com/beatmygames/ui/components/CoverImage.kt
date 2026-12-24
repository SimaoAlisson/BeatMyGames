package com.beatmygames.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.beatmygames.R
import coil.request.ImageRequest
import com.beatmygames.data.CoverStorage
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.rememberReduceMotion
import java.io.File

private val placeholderPalette = listOf(
    Color(0xFF1A4A3A),
    Color(0xFF164656),
    Color(0xFF1C3E58),
    Color(0xFF234838),
    Color(0xFF1A3A4A),
    Color(0xFF204450)
)

fun placeholderColor(title: String): Color {
    if (title.isBlank()) return placeholderPalette.first()
    val index = title.lowercase().fold(0) { acc, char -> acc + char.code } % placeholderPalette.size
    return placeholderPalette[index]
}

@Composable
fun CoverImage(
    file: File?,
    title: String,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
    remoteUrl: String? = null
) {
    val shape = RoundedCornerShape(corner)
    val reduceMotion = rememberReduceMotion()
    val model: Any? = remoteUrl ?: file
    Box(
        modifier = modifier
            .clip(shape)
            .background(placeholderColor(title)),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(model)
                    .crossfade(if (reduceMotion) 0 else 120)
                    .apply {
                        if (remoteUrl != null) {
                            setHeader("User-Agent", CoverStorage.USER_AGENT)
                        }
                    }
                    .build(),
                contentDescription = stringResource(R.string.cover_of, title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                style = MaterialTheme.typography.headlineSmall,
                color = ShelfColors.xbox
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(18.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x33FFFFFF), Color.Transparent)
                    )
                )
        )
    }
}
