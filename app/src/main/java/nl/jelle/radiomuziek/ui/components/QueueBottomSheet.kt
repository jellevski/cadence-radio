package nl.jelle.radiomuziek.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.model.QueueEntry

/**
 * Wachtrij-bottomsheet (Fase C1) met drag-to-reorder: toont de huidige +
 * volgende items uit Media3's playlist, en laat de gebruiker ze herordenen
 * door een rij lang ingedrukt te houden en te slepen (drag-handle rechts),
 * direct afspelen ("speel nu"), of verwijderen. Herordenen roept
 * [onMove] per visuele swap aan zodat de Media3-playlist zelf ook meeschuift
 * — niet alleen de UI-lijst, anders raakt de volgorde-in-beeld los van wat er
 * echt afspeelt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<QueueEntry>,
    onDismiss: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (index: Int) -> Unit,
    onPlayNow: (index: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.heightIn(max = 480.dp)) {
            Text(
                text = stringResource(R.string.music_queue),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            if (queue.isEmpty()) {
                Text(
                    text = stringResource(R.string.queue_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            } else {
                DraggableQueueList(
                    queue = queue,
                    onMove = onMove,
                    onRemove = onRemove,
                    onPlayNow = { index ->
                        onPlayNow(index)
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Drag-to-reorder-implementatie: een lange druk op de drag-handle start een
 * sleepactie; de verticale verplaatsing wordt vertaald naar een rij-index-
 * verschil, en bij het overschrijden van een rijhoogte wordt [onMove] exact
 * één keer aangeroepen voor die swap (geen continue stroom van move-calls per
 * pixel, dat zou de playlist laten "trillen").
 */
@Composable
private fun DraggableQueueList(
    queue: List<QueueEntry>,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (index: Int) -> Unit,
    onPlayNow: (index: Int) -> Unit
) {
    val listState = rememberLazyListState()
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val rowHeightPx = remember { mutableIntStateOf(0) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(queue, key = { _, entry -> entry.mediaId + "-" + entry.index }) { index, entry ->
            val isDragging = draggingIndex == index
            QueueRow(
                entry = entry,
                modifier = Modifier
                    .graphicsLayer {
                        translationY = if (isDragging) dragOffsetY else 0f
                    }
                    .pointerInput(entry.mediaId) {
                        if (rowHeightPx.intValue == 0) rowHeightPx.intValue = size.height
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingIndex = index
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY += dragAmount.y
                                val rowHeight = rowHeightPx.intValue.takeIf { it > 0 } ?: return@detectDragGesturesAfterLongPress
                                val currentDragIndex = draggingIndex ?: return@detectDragGesturesAfterLongPress
                                val steps = (dragOffsetY / rowHeight).toInt()
                                if (steps != 0) {
                                    val targetIndex = (currentDragIndex + steps).coerceIn(0, queue.lastIndex)
                                    if (targetIndex != currentDragIndex) {
                                        onMove(currentDragIndex, targetIndex)
                                        draggingIndex = targetIndex
                                        dragOffsetY -= steps * rowHeight
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            }
                        )
                    },
                onRemove = { onRemove(index) },
                onPlayNow = { onPlayNow(index) }
            )
        }
    }
}

@Composable
private fun QueueRow(
    entry: QueueEntry,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit,
    onPlayNow: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isCurrent) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (entry.isCurrent) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.subtitle.isNotBlank()) {
                    Text(
                        text = entry.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!entry.isCurrent) {
                IconButton(onClick = onPlayNow, modifier = Modifier.width(36.dp).height(36.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.action_play))
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.width(36.dp).height(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.queue_remove))
            }
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = stringResource(R.string.queue_drag_handle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
