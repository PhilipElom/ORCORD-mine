package com.music.ochord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.ochord.ui.components.backdrop.Backdrop
import dev.chrisbanes.haze.HazeState

private val DialogDestructiveRed = Color(0xFFD94A38)
private val DialogAccentBlue = Color(0xFF007AFF)

/**
 * Confirmation dialog shown when tapping the completed checkmark (`✓`) button
 * on a fully downloaded playlist. Matches the Apple Music dialog layout and
 * adapts dynamically to Solid / Frosted / Liquid glass chrome surface modes.
 */
@Composable
fun PlaylistDownloadDialog(
    isFavouriteSongs: Boolean,
    hazeState: HazeState?,
    backdrop: Backdrop? = null,
    onRemoveDownloads: () -> Unit,
    onDeleteFromLibrary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val menuColors = iosMenuColors()
    val message = if (isFavouriteSongs) {
        "Do you want to remove Favourite Songs from your downloads?"
    } else {
        "Do you want to remove this playlist from your downloads or delete it from your library?"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SCRIM_COLOR)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            )
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 270.dp, max = 330.dp)
                .fillMaxWidth(0.88f)
                .iosMenuPanel(
                    colors = menuColors,
                    translucent = true,
                    backdrop = backdrop,
                    hazeState = hazeState,
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                )
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                DialogTextButton(
                    label = "REMOVE DOWNLOADS",
                    color = DialogDestructiveRed,
                    onClick = onRemoveDownloads,
                )
                if (!isFavouriteSongs) {
                    Spacer(Modifier.height(6.dp))
                    DialogTextButton(
                        label = "DELETE FROM LIBRARY",
                        color = DialogDestructiveRed,
                        onClick = onDeleteFromLibrary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                DialogTextButton(
                    label = "CANCEL",
                    color = DialogAccentBlue,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun DialogTextButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        ),
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    )
}
