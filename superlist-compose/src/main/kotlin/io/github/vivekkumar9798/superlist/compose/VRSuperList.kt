package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.R
import io.github.vivekkumar9798.superlist.compose.accessibility.LocalRowActions
import io.github.vivekkumar9798.superlist.compose.accessibility.rowActions
import io.github.vivekkumar9798.superlist.compose.log.LoggedRow
import io.github.vivekkumar9798.superlist.compose.paging.LoadMoreKey
import io.github.vivekkumar9798.superlist.compose.paging.Viewport
import io.github.vivekkumar9798.superlist.compose.reorder.rememberReorderState
import io.github.vivekkumar9798.superlist.compose.reorder.reorderable
import io.github.vivekkumar9798.superlist.compose.state.AnimatedRow
import io.github.vivekkumar9798.superlist.compose.state.ListCallbacks
import io.github.vivekkumar9798.superlist.compose.state.ListScroll
import io.github.vivekkumar9798.superlist.compose.state.ListSlots
import io.github.vivekkumar9798.superlist.compose.state.SuperListDefaults
import io.github.vivekkumar9798.superlist.compose.state.SuperListFrame
import io.github.vivekkumar9798.superlist.compose.state.rememberSuperListController
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.paging.LoadMoreTrigger
import io.github.vivekkumar9798.superlist.style.DividerVisibility

internal val LocalSlidingRows = compositionLocalOf { false }

@Composable
public fun <T : Any> VRSuperList(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    controller: SuperListController = rememberSuperListController(),
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    loadMoreThreshold: Int = LoadMoreTrigger.DEFAULT_THRESHOLD,
    stackFromEnd: Boolean = false,
    itemAnimation: ItemAnimation = ItemAnimation.NONE,
    contentType: (T) -> Any? = { null },
    isStickyHeader: ((T) -> Boolean)? = null,
    onRefresh: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onLoadMoreTop: (() -> Unit)? = null,
    onLoadMoreBottom: (() -> Unit)? = null,
    onMove: ((from: Int, to: Int) -> Unit)? = null,
    canDrag: (T) -> Boolean = { isStickyHeader?.invoke(it) != true },
    loading: @Composable () -> Unit = { SuperListDefaults.Loading() },
    empty: @Composable () -> Unit = { SuperListDefaults.Empty() },
    error: @Composable (cause: Throwable?, retry: () -> Unit) -> Unit = { _, retry ->
        SuperListDefaults.Error(onRetry = retry.takeIf { onRetry != null })
    },
    loadMore: @Composable (state: LoadMoreState, retry: () -> Unit) -> Unit = { state, retry ->
        SuperListDefaults.LoadMore(state, retry)
    },
    dividerVisibility: DividerVisibility = DividerVisibility.VISIBLE,
    divider: (@Composable () -> Unit)? = null,
    itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
) {
    val scroll = ListScroll(
        firstIndex = { listState.firstVisibleItemIndex },
        isScrolling = { listState.isScrollInProgress },
        viewport = {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            Viewport(
                first = if (visible.isEmpty()) -1 else listState.firstVisibleItemIndex,
                last = visible.lastOrNull()?.index ?: -1,
                laidOut = info.totalItemsCount,
            )
        },
    )
    val positioned = startAtEnd(stackFromEnd, items.lastIndex, controller, listState)
    if (stackFromEnd) KeepEndVisible(listState)

    SuperListFrame(
        items = items,
        key = key,
        modifier = modifier,
        controller = controller,
        scroll = scroll,
        topPadding = contentPadding.calculateTopPadding(),
        loadMoreThreshold = loadMoreThreshold,
        callbacks = ListCallbacks(onRefresh, onRetry, onLoadMoreTop, onLoadMoreBottom),
        slots = ListSlots(loading, empty, error, loadMore),
        canLoadMore = positioned,
    ) { rows, entrance, footer ->
        val moveRow: ((Int, Int) -> Unit)? = onMove?.let { move ->
            { from, to ->
                val source = rows.sourceIndex(from)
                val target = rows.sourceIndex(to)
                move(source, target)
                controller.log(SuperListEvent.ItemMoved(source, target))
            }
        }
        val reorder = rememberReorderState(listState, { index -> canDrag(rows[index]) }, moveRow)
        val upLabel = stringResource(R.string.vrslc_move_up)
        val downLabel = stringResource(R.string.vrslc_move_down)
        fun moves(index: Int): List<CustomAccessibilityAction> {
            if (moveRow == null || !canDrag(rows[index])) return emptyList()
            fun action(label: String, targets: IntProgression) = targets.firstOrNull { canDrag(rows[it]) }?.let { target ->
                CustomAccessibilityAction(label) {
                    moveRow(index, target)
                    true
                }
            }
            return listOfNotNull(
                action(upLabel, index - 1 downTo 0),
                action(downLabel, index + 1..rows.lastIndex),
            )
        }
        val slides = LocalSlidingRows.current
        val row: @Composable LazyItemScope.(Int) -> Unit = { index ->
            val item = rows[index]
            val line = divider.takeIf { index < rows.lastIndex }
            val content: @Composable () -> Unit = {
                val source = rows.sourceIndex(index)
                val actions = moves(index)
                CompositionLocalProvider(LocalRowActions provides actions) {
                    LoggedRow(controller, source, item) {
                        Box(Modifier.rowActions(actions)) { itemContent(source, item) }
                    }
                }
                if (line != null) Divider(dividerVisibility, line)
            }
            val dragged = reorder?.draggedKey == key(item)
            val moving = when {
                dragged -> Modifier
                slides -> Modifier.animateItem()
                reorder != null || itemAnimation != ItemAnimation.NONE -> Modifier.animateItem(fadeInSpec = null)
                else -> Modifier
            }
            val touch = if (reorder == null || !canDrag(item)) moving else moving.reorderable(reorder, key(item))
            if (itemAnimation == ItemAnimation.NONE) {
                Column(touch) { content() }
            } else {
                AnimatedRow(itemAnimation, entrance, key(item), index, scroll, touch, content)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = verticalArrangement,
        ) {
            var start = 0
            while (start < rows.size) {
                val from = start
                if (isStickyHeader != null && isStickyHeader(rows[from])) {
                    stickyHeader(key(rows[from]), contentType(rows[from])) { row(from) }
                    start++
                } else {
                    while (start < rows.size && isStickyHeader?.invoke(rows[start]) != true) {
                        start = if (isStickyHeader == null) rows.size else start + 1
                    }
                    items(
                        count = start - from,
                        key = { key(rows[from + it]) },
                        contentType = { contentType(rows[from + it]) },
                    ) { row(from + it) }
                }
            }
            if (footer != null) item(LoadMoreKey.Footer, LoadMoreKey.Footer) { footer() }
        }
    }
}

@Composable
private fun startAtEnd(
    enabled: Boolean,
    lastIndex: Int,
    controller: SuperListController,
    listState: LazyListState,
): Boolean {
    val state by controller.state.collectAsState()
    var positioned by rememberSaveable { mutableStateOf(!enabled) }
    if (!positioned && state.content == ContentState.Content && lastIndex >= 0) {
        SideEffect {
            listState.requestScrollToItem(lastIndex)
            positioned = true
        }
    }
    return positioned
}

private class EndAnchor(val height: Int, val key: Any?, val fromEnd: Int)

@Composable
private fun KeepEndVisible(listState: LazyListState) {
    LaunchedEffect(listState) {
        fun anchor() = with(listState.layoutInfo) {
            val row = visibleItemsInfo.firstOrNull { it.index == listState.firstVisibleItemIndex }
            EndAnchor(viewportSize.height, row?.key, (row?.offset ?: 0) - viewportEndOffset)
        }
        var last = anchor()
        snapshotFlow { listState.layoutInfo }.collect { info ->
            val previous = last
            if (previous.height > 0 && info.viewportSize.height > 0 && info.viewportSize.height != previous.height) {
                val row = info.visibleItemsInfo.firstOrNull { it.key == previous.key }
                if (row != null) {
                    listState.dispatchRawDelta((row.offset - info.viewportEndOffset - previous.fromEnd).toFloat())
                }
            }
            last = anchor()
        }
    }
}

@Composable
private fun Divider(visibility: DividerVisibility, content: @Composable () -> Unit) {
    when (visibility) {
        DividerVisibility.VISIBLE -> content()
        DividerVisibility.INVISIBLE -> Box(Modifier.alpha(0f).clearAndSetSemantics { }) { content() }
        DividerVisibility.GONE -> Unit
    }
}
