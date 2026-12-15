package io.github.vivekkumar9798.superlist.compose.state

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.animation.RowEntrance
import io.github.vivekkumar9798.superlist.compose.animation.rowEntrance
import io.github.vivekkumar9798.superlist.compose.paging.LoadMoreEffect
import io.github.vivekkumar9798.superlist.compose.paging.Viewport
import io.github.vivekkumar9798.superlist.compose.paging.hasIndicator
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState

internal class ListScroll(
    val firstIndex: () -> Int,
    val isScrolling: () -> Boolean,
    val viewport: () -> Viewport,
)

internal class ListCallbacks(
    val onRefresh: (() -> Unit)?,
    val onRetry: (() -> Unit)?,
    val onLoadMoreTop: (() -> Unit)?,
    val onLoadMoreBottom: (() -> Unit)?,
)

internal class ListSlots(
    val loading: @Composable () -> Unit,
    val empty: @Composable () -> Unit,
    val error: @Composable (cause: Throwable?, retry: () -> Unit) -> Unit,
    val loadMore: @Composable (state: LoadMoreState, retry: () -> Unit) -> Unit,
)

@Composable
internal fun <T : Any> SuperListFrame(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier,
    controller: SuperListController,
    scroll: ListScroll,
    topPadding: Dp,
    loadMoreThreshold: Int,
    callbacks: ListCallbacks,
    slots: ListSlots,
    canLoadMore: Boolean = true,
    list: @Composable (rows: UniqueRows<T>, entrance: RowEntrance, footer: (@Composable () -> Unit)?) -> Unit,
) {
    val state by controller.state.collectAsState()
    val rows by remember(items) { derivedStateOf { UniqueRows.of(items, key) } }
    val showFooter = callbacks.onLoadMoreBottom != null && state.bottom.hasIndicator

    val entrance = remember(controller) { RowEntrance() }
    if (state.content == ContentState.Loading) SideEffect { entrance.reset() }

    for ((edge, onLoadMore) in listOf(Edge.TOP to callbacks.onLoadMoreTop, Edge.BOTTOM to callbacks.onLoadMoreBottom)) {
        LoadMoreEffect(
            edge = edge,
            controller = controller,
            threshold = loadMoreThreshold,
            itemCount = rows.size,
            sourceCount = rows.sourceCount,
            footerCount = if (showFooter) 1 else 0,
            enabled = canLoadMore,
            onLoadMore = onLoadMore,
            viewport = scroll.viewport,
        )
    }

    val footer: @Composable () -> Unit = {
        slots.loadMore(state.bottom) {
            if (controller.retryLoadMore(Edge.BOTTOM)) callbacks.onLoadMoreBottom?.invoke()
        }
    }
    SuperListScaffold(
        state = state,
        controller = controller,
        isEmpty = rows.isEmpty(),
        atTop = { scroll.firstIndex() == 0 },
        topPadding = topPadding,
        modifier = modifier,
        callbacks = callbacks,
        slots = slots,
    ) { list(rows, entrance, footer.takeIf { showFooter }) }
}

@Composable
internal fun AnimatedRow(
    animation: ItemAnimation,
    entrance: RowEntrance,
    key: Any,
    index: Int,
    scroll: ListScroll,
    moving: Modifier,
    content: @Composable () -> Unit,
) {
    Column(moving.rowEntrance(animation, entrance, key, index, scroll.isScrolling)) { content() }
}
