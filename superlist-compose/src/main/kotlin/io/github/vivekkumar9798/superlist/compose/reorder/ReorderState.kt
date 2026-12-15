package io.github.vivekkumar9798.superlist.compose.reorder

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import io.github.vivekkumar9798.superlist.compose.paging.LoadMoreKey

internal class ReorderState(private val listState: LazyListState) {
    var onMove: (from: Int, to: Int) -> Unit = { _, _ -> }
    var canDrag: (index: Int) -> Boolean = { true }
    var draggedKey: Any? by mutableStateOf(null)
        private set
    private var startOffset by mutableFloatStateOf(0f)
    private var dragged by mutableFloatStateOf(0f)
    private var movedFrom = -1
    private var movedTo: Any? = null
    private var framesWaited = 0
    private var refused: Any? = null

    fun start(key: Any) {
        val row = find(key) ?: return
        startOffset = row.offset.toFloat()
        dragged = 0f
        movedFrom = -1
        refused = null
        draggedKey = key
    }

    fun drag(distance: Float) {
        if (draggedKey == null) return
        dragged += distance
        moveIfNeeded()
    }

    fun end() {
        draggedKey = null
    }

    fun translationOf(key: Any): Float {
        if (key != draggedKey) return 0f
        val row = find(key) ?: return 0f
        return startOffset + dragged - row.offset
    }

    suspend fun scrollAtEdges() {
        while (draggedKey != null) {
            withFrameNanos { }
            stopWaitingForRefusedMove()
            val distance = distancePastEdge()
            if (distance != 0f) {
                listState.scrollBy(distance * SCROLL_SPEED)
                moveIfNeeded()
            }
        }
    }

    private fun stopWaitingForRefusedMove() {
        if (movedFrom < 0 || ++framesWaited < MAX_FRAMES_TO_WAIT) return
        refused = movedTo
        movedFrom = -1
    }

    private fun distancePastEdge(): Float {
        val row = draggedKey?.let(::find) ?: return 0f
        val info = listState.layoutInfo
        val top = startOffset + dragged
        val bottom = top + row.size
        return when {
            top < info.viewportStartOffset && dragged < 0f -> top - info.viewportStartOffset
            bottom > info.viewportEndOffset && dragged > 0f -> bottom - info.viewportEndOffset
            else -> 0f
        }
    }

    private fun moveIfNeeded() {
        val row = draggedKey?.let(::find) ?: return
        if (row.index == movedFrom) return
        if (movedFrom >= 0) refused = null
        movedFrom = -1
        val top = startOffset + dragged
        val bottom = top + row.size
        val target = rows().lastOrNull { it.index > row.index && bottom > it.offset + it.size / 2f }
            ?: rows().firstOrNull { it.index < row.index && top < it.offset + it.size / 2f }
            ?: return
        if (target.key == refused) return
        val first = listState.firstVisibleItemIndex
        if (row.index == first || target.index == first) {
            listState.requestScrollToItem(first, listState.firstVisibleItemScrollOffset)
        }
        movedFrom = row.index
        movedTo = target.key
        framesWaited = 0
        onMove(row.index, target.index)
    }

    private fun rows() = listState.layoutInfo.visibleItemsInfo.filter {
        it.key != LoadMoreKey.Footer && it.index >= listState.firstVisibleItemIndex && canDrag(it.index)
    }

    private fun find(key: Any): LazyListItemInfo? = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    private companion object {
        const val SCROLL_SPEED = 0.12f
        const val MAX_FRAMES_TO_WAIT = 20
    }
}

@Composable
internal fun rememberReorderState(
    listState: LazyListState,
    canDrag: (index: Int) -> Boolean,
    onMove: ((from: Int, to: Int) -> Unit)?,
): ReorderState? {
    if (onMove == null) return null
    val state = remember(listState) { ReorderState(listState) }
    SideEffect {
        state.onMove = onMove
        state.canDrag = canDrag
    }
    LaunchedEffect(state, state.draggedKey) { state.scrollAtEdges() }
    return state
}

internal fun Modifier.reorderable(state: ReorderState, key: Any): Modifier = this
    .zIndex(if (key == state.draggedKey) 1f else 0f)
    .graphicsLayer { translationY = state.translationOf(key) }
    .pointerInput(state, key) {
        detectDragGesturesAfterLongPress(
            onDragStart = { state.start(key) },
            onDragEnd = state::end,
            onDragCancel = state::end,
        ) { change, amount ->
            change.consume()
            state.drag(amount.y)
        }
    }
