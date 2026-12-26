package com.music.ochord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ochord.ui.components.backdrop.Backdrop
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.ui.screens.LibraryLink
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.painterResource as composePainterResource

/**
 * Drag-to-reorder modal card for Library category rows. Mirrors
 * [HomeLayoutDialog]'s fixed-pitch non-lazy drag architecture so rows never
 * recycle mid-drag, and adapts cleanly to Solid / Frosted / Liquid glass modes.
 */
@Composable
fun EditLibraryCategoriesDialog(
    links: List<LibraryLink>,
    hazeState: HazeState?,
    backdrop: Backdrop? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val savedOrder by AppSettings.libraryCategoryOrder.collectAsStateWithLifecycle()
    val hiddenCategories by AppSettings.hiddenLibraryCategories.collectAsStateWithLifecycle()
    val menuColors = iosMenuColors()

    val persistVisibleOrder: (List<LibraryLink>) -> Unit = { reorderedVisible ->
        val visibleIds = reorderedVisible.mapNotNull { it.item.browseId }
        val hiddenExisting = savedOrder.filterNot { it in visibleIds }
        AppSettings.setLibraryCategoryOrder(visibleIds + hiddenExisting)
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
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = ALERT_WIDTH, max = 330.dp)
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
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Edit Categories",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.W600,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Check categories to show them, and drag handles to reorder.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            ReorderableCategoryList(
                links = links,
                hiddenCategories = hiddenCategories,
                onToggleVisible = AppSettings::toggleLibraryCategoryVisible,
                onReorder = persistVisibleOrder,
            )

            AlertRule()
            AlertAction(
                label = "Reset to Default",
                emphasised = false,
                enabled = savedOrder.isNotEmpty() || hiddenCategories.isNotEmpty(),
                onClick = {
                    AppSettings.setLibraryCategoryOrder(emptyList())
                    AppSettings.setHiddenLibraryCategories(emptySet())
                },
            )
            AlertRule()
            AlertAction(
                label = "Done",
                emphasised = true,
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ReorderableCategoryList(
    links: List<LibraryLink>,
    hiddenCategories: Set<String>,
    onToggleVisible: (String) -> Unit,
    onReorder: (List<LibraryLink>) -> Unit,
) {
    var liveOrder by remember(links) { mutableStateOf(links) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    val defaultRowHeightPx = with(LocalDensity.current) { 52.dp.roundToPx() }
    var rowHeightPx by remember { mutableIntStateOf(defaultRowHeightPx) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        liveOrder.forEachIndexed { index, link ->
            val itemKey = link.item.browseId ?: link.item.title
            key(itemKey) {
                val isDragged = draggedKey == itemKey
                val isVisible = itemKey !in hiddenCategories
                val rowAlpha = if (isVisible) 1f else 0.6f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragged) 2f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffset else 0f
                            scaleX = if (isDragged) 1.02f else 1f
                            scaleY = if (isDragged) 1.02f else 1f
                            shadowElevation = if (isDragged) 12f else 0f
                        }
                        .background(
                            if (isDragged) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f)
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onToggleVisible(itemKey) }
                        .onSizeChanged { if (it.height > 0 && rowHeightPx != it.height) rowHeightPx = it.height }
                        .heightIn(min = 52.dp)
                        .padding(start = 10.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleVisible(itemKey) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val boxShape = RoundedCornerShape(5.dp)
                        if (isVisible) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(boxShape)
                                    .background(MaterialTheme.colorScheme.onSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Visible",
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        shape = boxShape,
                                    ),
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    val logo = link.logo
                    if (logo != null) {
                        Icon(
                            painter = composePainterResource(logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(22.dp).alpha(rowAlpha),
                        )
                    } else {
                        Icon(
                            imageVector = link.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp).alpha(rowAlpha),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = link.item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).alpha(rowAlpha),
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .pointerInput(itemKey, rowHeightPx) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggedKey = itemKey
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggedKey = null
                                        dragOffset = 0f
                                        liveOrder = links
                                    },
                                    onDragEnd = {
                                        val committed = liveOrder
                                        draggedKey = null
                                        dragOffset = 0f
                                        onReorder(committed)
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (rowHeightPx <= 0) return@detectDragGestures
                                        dragOffset += amount.y
                                        val currentIdx = liveOrder.indexOfFirst { (it.item.browseId ?: it.item.title) == itemKey }
                                        if (currentIdx == -1) return@detectDragGestures
                                        val step = rowHeightPx.toFloat()
                                        if (dragOffset > step * 0.5f && currentIdx < liveOrder.lastIndex) {
                                            val mutable = liveOrder.toMutableList()
                                            val moved = mutable.removeAt(currentIdx)
                                            mutable.add(currentIdx + 1, moved)
                                            liveOrder = mutable
                                            dragOffset -= step
                                        } else if (dragOffset < -step * 0.5f && currentIdx > 0) {
                                            val mutable = liveOrder.toMutableList()
                                            val moved = mutable.removeAt(currentIdx)
                                            mutable.add(currentIdx - 1, moved)
                                            liveOrder = mutable
                                            dragOffset += step
                                        }
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                if (index < liveOrder.lastIndex && !isDragged) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 88.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    )
                }
            }
        }
    }
}
