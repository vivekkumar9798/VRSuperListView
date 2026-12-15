package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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

@Composable
public fun <T : Any> VRSuperGrid(
    items: List<T>,
    key: (T) -> Any,
    columns: GridCells,
    modifier: Modifier = Modifier,
    controller: SuperListController = rememberSuperListController(),
    gridState: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    loadMoreThreshold: Int = LoadMoreTrigger.DEFAULT_THRESHOLD,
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
    itemContent: @Composable LazyGridItemScope.(index: Int, item: T) -> Unit,
) {
    val state by controller.state.collectAsState()
    val rows = remember(items) { items.distinctBy(key) }
    val showFooter = onLoadMoreBottom != null && state.bottom.hasIndicator
    val footerCount = if (showFooter) 1 else 0

    val entrance = remember(controller) { RowEntrance() }
    if (state.content == ContentState.Loading) SideEffect { entrance.reset() }

    val viewport = {
        val info = gridState.layoutInfo
        val visible = info.visibleItemsInfo
        Viewport(visible.firstOrNull()?.index ?: -1, visible.lastOrNull()?.index ?: -1, info.totalItemsCount)
    }
    LoadMoreEffect(
        edge = Edge.TOP,
        controller = controller,
        threshold = loadMoreThreshold,
        itemCount = rows.size,
        footerCount = footerCount,
        enabled = true,
        onLoadMore = onLoadMoreTop,
        viewport = viewport,
    )
    LoadMoreEffect(
        edge = Edge.BOTTOM,
        controller = controller,
        threshold = loadMoreThreshold,
        itemCount = rows.size,
        footerCount = footerCount,
        enabled = true,
        onLoadMore = onLoadMoreBottom,
        viewport = viewport,
    )

    SuperListScaffold(
        state = state,
        controller = controller,
        isEmpty = rows.isEmpty(),
        atTop = { gridState.firstVisibleItemIndex == 0 },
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
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = contentPadding,
            verticalArrangement = verticalArrangement,
            horizontalArrangement = horizontalArrangement,
        ) {
            itemsIndexed(
                items = rows,
                key = { _, item -> key(item) },
                contentType = { _, item -> contentType(item) },
            ) { index, item ->
                if (itemAnimation == ItemAnimation.NONE) {
                    itemContent(index, item)
                } else {
                    val entering = Modifier
                        .animateItem(fadeInSpec = null)
                        .rowEntrance(itemAnimation, entrance, key(item), index) { gridState.isScrollInProgress }
                    Box(entering) { itemContent(index, item) }
                }
            }
            if (showFooter) {
                item(
                    key = LoadMoreKey.Footer,
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = LoadMoreKey.Footer,
                ) {
                    loadMore(state.bottom) {
                        if (controller.retryLoadMore(Edge.BOTTOM)) onLoadMoreBottom?.invoke()
                    }
                }
            }
        }
    }
}
