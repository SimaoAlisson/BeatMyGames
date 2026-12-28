package com.beatmygames.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.beatmygames.R
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.accentBrush

private val ButtonShape = RoundedCornerShape(8.dp)

@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = ShelfColors.xbox,
            contentColor = ShelfColors.onAccent,
            disabledContainerColor = ShelfColors.xbox.copy(alpha = 0.4f),
            disabledContentColor = ShelfColors.onAccent.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = ButtonShape,
        border = BorderStroke(1.dp, ShelfColors.aero.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = ShelfColors.parchment,
            disabledContentColor = ShelfColors.mist
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun dashboardFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ShelfColors.parchment,
    unfocusedTextColor = ShelfColors.parchment,
    disabledTextColor = ShelfColors.mist,
    focusedBorderColor = ShelfColors.aero,
    unfocusedBorderColor = ShelfColors.line,
    disabledBorderColor = ShelfColors.line,
    focusedLabelColor = ShelfColors.aero,
    unfocusedLabelColor = ShelfColors.mist,
    cursorColor = ShelfColors.xbox,
    focusedPlaceholderColor = ShelfColors.mist,
    unfocusedPlaceholderColor = ShelfColors.mist,
    errorBorderColor = ShelfColors.danger,
    errorLabelColor = ShelfColors.danger,
    errorCursorColor = ShelfColors.danger,
    focusedContainerColor = ShelfColors.blade.copy(alpha = 0.45f),
    unfocusedContainerColor = ShelfColors.blade.copy(alpha = 0.28f)
)

@Composable
fun DashboardLoader(modifier: Modifier = Modifier.size(28.dp)) {
    CircularProgressIndicator(
        modifier = modifier,
        strokeWidth = 2.dp,
        color = ShelfColors.xbox,
        trackColor = ShelfColors.aero.copy(alpha = 0.25f)
    )
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun IconTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val active = selected || hovered || pressed
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) ShelfColors.xbox else ShelfColors.blade.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = if (active) ShelfColors.xbox else ShelfColors.line,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GlossAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accentBrush())
            .border(
                1.dp,
                if (hovered) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.28f),
                RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = stringResource(R.string.add_game),
            tint = ShelfColors.onAccent
        )
    }
}

@Composable
fun BladeLabel(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .background(ShelfColors.xbox, RoundedCornerShape(2.dp))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = ShelfColors.aero
        )
    }
}
