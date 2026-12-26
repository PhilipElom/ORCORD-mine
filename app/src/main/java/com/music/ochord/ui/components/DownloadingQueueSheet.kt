package com.music.ochord.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.ochord.data.model.ROW_ART_PX
import com.music.ochord.data.model.artworkAt
import com.music.ochord.download.DownloadProgress
import com.music.ochord.download.DownloadSession
import com.music.ochord.download.Downloads

/**
 * Apple Music-style "Downloading" modal sheet opened from the Library top-left
 * Download Queue button:
 * - Clean top clearance below the status bar
 * - Top bar: back arrow left, "Downloading" centered, close `×` right
 * - Centered "Pause All Downloads" / "Resume All Downloads" button
 * - Queued / active / paused rows with square artwork, title, interactive
 *   circular progress ring (tap to pause/resume), and cancel `×` button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadingQueueSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val session by DownloadSession.state.collectAsStateWithLifecycle()
    val allPaused by Downloads.allPaused.collectAsStateWithLifecycle()
    val pausedIds by Downloads.pausedIds.collectAsStateWithLifecycle()

    val queueItems = remember(session.items) {
        session.items
            .filterNot { it.progress.settled }
            .sortedBy { it.sequence }
    }
    val hasActive = queueItems.isNotEmpty()
    val everythingPaused = hasActive && (allPaused || queueItems.all { it.videoId in pausedIds || it.progress is DownloadProgress.Paused })

    DisposableEffect(Unit) {
        onDispose { DownloadSession.markSeen() }
    }

    val accent = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = Color.Transparent,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 24.dp),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                // Header: Back left, "Downloading" centered, Close × right
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "Downloading",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = accent,
                        )
                    }
                }

                if (hasActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = {
                                if (everythingPaused) Downloads.resumeAll(context)
                                else Downloads.pauseAll()
                            },
                        ) {
                            Text(
                                text = if (everythingPaused) "Resume All Downloads" else "Pause All Downloads",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.sp,
                                ),
                                color = accent,
                            )
                        }
                    }
                }

                if (queueItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No active downloads",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(queueItems, key = { it.videoId }) { item ->
                            val isPaused = allPaused ||
                                item.videoId in pausedIds ||
                                item.progress is DownloadProgress.Paused
                            val fraction = (item.progress as? DownloadProgress.Running)?.fraction
                            val isRunning = item.progress is DownloadProgress.Running && !isPaused
                            DownloadingRow(
                                title = item.song.title,
                                thumbnailUrl = item.song.artworkAt(ROW_ART_PX),
                                isRunning = isRunning,
                                isPaused = isPaused,
                                fraction = fraction,
                                accent = accent,
                                onTogglePause = {
                                    if (isPaused) Downloads.resumeOne(context, item.videoId)
                                    else Downloads.pauseOne(item.videoId)
                                },
                                onCancel = { Downloads.cancel(item.videoId) },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadingRow(
    title: String,
    thumbnailUrl: String?,
    isRunning: Boolean,
    isPaused: Boolean,
    fraction: Float?,
    accent: Color,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        // Interactive circular progress ring: tap to pause or resume this song.
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onTogglePause),
            contentAlignment = Alignment.Center,
        ) {
            val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            val ringColor = if (isRunning) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            val sweep = when {
                isRunning && fraction != null && fraction > 0f -> (fraction * 360f).coerceIn(18f, 360f)
                isRunning -> 90f
                else -> 0f
            }
            Canvas(modifier = Modifier.size(22.dp)) {
                val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = if (isRunning) trackColor else ringColor, style = stroke)
                if (sweep > 0f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke,
                    )
                }
            }
            if (isPaused) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume download",
                    tint = accent,
                    modifier = Modifier.size(13.dp),
                )
            } else if (isRunning) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = "Pause download",
                    tint = accent,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
        IconButton(
            onClick = onCancel,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cancel download",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
