package com.music.ochord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Hosted by the platform so shared player controls track the current glass preferences. */
val LocalControlGlass = compositionLocalOf<(Shape, Color, Color) -> Modifier> {
    { shape, face, ink ->
        Modifier.clip(shape).background(face).border(.5.dp, ink.copy(alpha = .10f), shape)
    }
}

@Composable
fun Modifier.ochordButtonFace(face: Color, tint: Color, shape: Shape = CircleShape): Modifier =
    then(LocalControlGlass.current(shape, face, tint))

@Composable
fun OchordButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val face = if (enabled) colors.containerColor else colors.disabledContainerColor
    val tint = if (enabled) colors.contentColor else colors.disabledContentColor
    CompositionLocalProvider(LocalContentColor provides tint) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
            Row(
                modifier = modifier.minimumInteractiveComponentSize()
                    .ochordButtonFace(face, tint, shape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    .defaultMinSize(minWidth = 56.dp, minHeight = 40.dp)
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun OchordTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    colors: ButtonColors = ButtonDefaults.textButtonColors(
        containerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .045f),
    ),
    content: @Composable RowScope.() -> Unit,
) = OchordButton(onClick, modifier, enabled, colors = colors, contentPadding = contentPadding, content = content)

@Composable
fun artworkButtonColors() = ButtonDefaults.textButtonColors(
    containerColor = Color.Black.copy(alpha = .22f),
    contentColor = Color.White,
    disabledContainerColor = Color.Black.copy(alpha = .12f),
    disabledContentColor = Color.White.copy(alpha = .42f),
)
