package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.animation.RowEntrance
import io.github.vivekkumar9798.superlist.compose.animation.rowEntrance
import io.github.vivekkumar9798.superlist.compose.paging.LoadMoreEffect
import io.github.vivekkumar9798.superlist.compose.paging.LoadMoreKey
import io.github.vivekkumar9798.superlist.compose.paging.Viewport
import io.github.vivekkumar9798.superlist.compose.paging.hasIndicator
import io.github.vivekkumar9798.superlist.compose.state.SuperListDefaults
import io.github.vivekkumar9798.superlist.compose.state.SuperListScaffold
import io.github.vivekkumar9798.superlist.compose.state.rememberSuperListController
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.paging.LoadMoreTrigger
import io.github.vivekkumar9798.superlist.style.DividerVisibility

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
    onRefresh: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onLoadMoreTop: (() -> Unit)? = null,
    onLoadMoreBottom: (() -> Unit)? = null,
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
    val state by controller.state.collectAsState()
    val rows = remember(items) { items.distinctBy(key) }
    val showFooter = onLoadMoreBottom != null && state.bottom.hasIndicator
    val footerCount = if (showFooter) 1 else 0
    var positioned by rememberSaveable { mutableStateOf(!stackFromEnd) }

    if (!positioned && state.content == ContentState.Content && rows.isNotEmpty()) {
        SideEffect {
            listState.requestScrollToItem(rows.lastIndex)
            positioned = true
        }
    }

    val entrance = remember(controller) { RowEntrance() }
    if (state.content == ContentState.Loading) SideEffect { entrance.reset() }

    val viewport = {
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo
        Viewport(visible.firstOrNull()?.index ?: -1, visible.lastOrNull()?.index ?: -1, info.totalItemsCount)
    }
    LoadMoreEffect(
        edge = Edge.TOP,
        controller = controller,
        threshold = loadMoreThreshold,
        itemCount = rows.size,
        footerCount = footerCount,
        enabled = positioned,
        onLoadMore = onLoadMoreTop,
        viewport = viewport,
    )
    LoadMoreEffect(
        edge = Edge.BOTTOM,
        controller = controller,
        threshold = loadMoreThreshold,
        itemCount = rows.size,
        footerCount = footerCount,
        enabled = positioned,
        onLoadMore = onLoadMoreBottom,
        viewport = viewport,
    )

    SuperListScaffold(
        state = state,
        controller = controller,
        isEmpty = rows.isEmpty(),
        atTop = { listState.firstVisibleItemIndex == 0 },
        topPadding = contentPadding.calculateTopPadding(),
        modifier = modifier,
        onRefresh = onRefresh,
        onRetry = onRetry,
        onLoadMoreTop = onLoadMoreTop,
        loading = loading,
        empty = empty,
        error = error,
        loadMore = loadMore,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = verticalArrangement,
        ) {
            itemsIndexed(
                items = rows,
                key = { _, item -> key(item) },
                contentType = { _, item -> contentType(item) },
            ) { index, item ->
                val line = divider.takeIf { index < rows.lastIndex }
                if (itemAnimation == ItemAnimation.NONE) {
                    itemContent(index, item)
                    if (line != null) Divider(dividerVisibility, line)
                } else {
                    val entering = Modifier
                        .animateItem(fadeInSpec = null)
                        .rowEntrance(itemAnimation, entrance, key(item), index) { listState.isScrollInProgress }
                    Column(entering) {
                        Box { itemContent(index, item) }
                        if (line != null) Divider(dividerVisibility, line)
                    }
                }
            }
            if (showFooter) {
                item(key = LoadMoreKey.Footer, contentType = LoadMoreKey.Footer) {
                    loadMore(state.bottom) {
                        if (controller.retryLoadMore(Edge.BOTTOM)) onLoadMoreBottom?.invoke()
                    }
                }
            }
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
