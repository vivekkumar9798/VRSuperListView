package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
public fun <T : Any> VRSuperRow(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    controller: SuperListController = rememberSuperListController(),
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    snap: Boolean = false,
    loadMoreThreshold: Int = LoadMoreTrigger.DEFAULT_THRESHOLD,
    itemAnimation: ItemAnimation = ItemAnimation.NONE,
    contentType: (T) -> Any? = { null },
    onRetry: (() -> Unit)? = null,
    onLoadMoreEnd: (() -> Unit)? = null,
    loading: @Composable () -> Unit = { SuperListDefaults.Loading() },
    empty: @Composable () -> Unit = { SuperListDefaults.Empty() },
    error: @Composable (cause: Throwable?, retry: () -> Unit) -> Unit = { _, retry ->
        SuperListDefaults.Error(onRetry = retry.takeIf { onRetry != null })
    },
    loadMore: @Composable (state: LoadMoreState, retry: () -> Unit) -> Unit = { state, retry ->
        SuperListDefaults.LoadMore(state, retry)
    },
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
    SuperListFrame(
        items = items,
        key = key,
        modifier = modifier,
        controller = controller,
        scroll = scroll,
        topPadding = 0.dp,
        loadMoreThreshold = loadMoreThreshold,
        callbacks = ListCallbacks(onRefresh = null, onRetry, onLoadMoreTop = null, onLoadMoreBottom = onLoadMoreEnd),
        slots = ListSlots(loading, empty, error, loadMore),
    ) { rows, entrance, footer ->
        LazyRow(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = verticalAlignment,
            flingBehavior = if (snap) rememberSnapFlingBehavior(listState) else ScrollableDefaults.flingBehavior(),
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
            if (footer != null) item(LoadMoreKey.Footer, LoadMoreKey.Footer) { footer() }
        }
    }
}
