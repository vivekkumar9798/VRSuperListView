package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.log.LoggedRow
import io.github.vivekkumar9798.superlist.compose.paging.LoadMoreKey
import io.github.vivekkumar9798.superlist.compose.paging.Viewport
import io.github.vivekkumar9798.superlist.compose.state.AnimatedRow
import io.github.vivekkumar9798.superlist.compose.state.ListCallbacks
import io.github.vivekkumar9798.superlist.compose.state.ListScroll
import io.github.vivekkumar9798.superlist.compose.state.ListSlots
import io.github.vivekkumar9798.superlist.compose.state.SuperListDefaults
import io.github.vivekkumar9798.superlist.compose.state.SuperListFrame
import io.github.vivekkumar9798.superlist.compose.state.rememberSuperListController
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.paging.LoadMoreTrigger

@Composable
public fun <T : Any> VRSuperStaggeredGrid(
    items: List<T>,
    key: (T) -> Any,
    columns: StaggeredGridCells,
    modifier: Modifier = Modifier,
    controller: SuperListController = rememberSuperListController(),
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalItemSpacing: Dp = 0.dp,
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
    itemContent: @Composable LazyStaggeredGridItemScope.(index: Int, item: T) -> Unit,
) {
    val scroll = ListScroll(
        firstIndex = { gridState.firstVisibleItemIndex },
        isScrolling = { gridState.isScrollInProgress },
        viewport = {
            val info = gridState.layoutInfo
            val visible = info.visibleItemsInfo
            Viewport(
                first = visible.minOfOrNull { it.index } ?: -1,
                last = visible.maxOfOrNull { it.index } ?: -1,
                laidOut = info.totalItemsCount,
            )
        },
    )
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
    ) { rows, entrance, footer ->
        LazyVerticalStaggeredGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = contentPadding,
            verticalItemSpacing = verticalItemSpacing,
            horizontalArrangement = horizontalArrangement,
        ) {
            itemsIndexed(
                items = rows,
                key = { _, item -> key(item) },
                contentType = { _, item -> contentType(item) },
            ) { index, item ->
                val source = rows.sourceIndex(index)
                val content: @Composable () -> Unit = {
                    LoggedRow(controller, source, item) { itemContent(source, item) }
                }
                if (itemAnimation == ItemAnimation.NONE) {
                    content()
                } else {
                    val moving = Modifier.animateItem(fadeInSpec = null)
                    AnimatedRow(itemAnimation, entrance, key(item), index, scroll, moving, content)
                }
            }
            if (footer != null) {
                item(
                    key = LoadMoreKey.Footer,
                    contentType = LoadMoreKey.Footer,
                    span = StaggeredGridItemSpan.FullLine,
                ) { footer() }
            }
        }
    }
}
