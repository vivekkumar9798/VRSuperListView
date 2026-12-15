package io.github.vivekkumar9798.superlist.compose.state

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.vivekkumar9798.superlist.compose.paging.hasIndicator
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.model.SuperListState

@Composable
public fun rememberSuperListController(): SuperListController = remember { SuperListController() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SuperListScaffold(
    state: SuperListState,
    controller: SuperListController,
    isEmpty: Boolean,
    atTop: () -> Boolean,
    topPadding: Dp,
    modifier: Modifier,
    onRefresh: (() -> Unit)?,
    onRetry: (() -> Unit)?,
    onLoadMoreTop: (() -> Unit)?,
    loading: @Composable () -> Unit,
    empty: @Composable () -> Unit,
    error: @Composable (cause: Throwable?, retry: () -> Unit) -> Unit,
    loadMore: @Composable (state: LoadMoreState, retry: () -> Unit) -> Unit,
    list: @Composable () -> Unit,
) {
    LaunchedEffect(controller, isEmpty) { controller.itemsChanged(isEmpty) }

    val body: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            when (val content = state.content) {
                ContentState.Loading -> loading()
                ContentState.Content -> list()
                ContentState.Empty -> Pullable { empty() }
                is ContentState.Error -> Pullable {
                    error(content.cause) {
                        if (onRetry != null && controller.state.value.content is ContentState.Error) {
                            controller.showLoading()
                            onRetry()
                        }
                    }
                }
            }
            val firstRowVisible by remember(atTop) { derivedStateOf(atTop) }
            val topBusy = state.content == ContentState.Content && state.top.hasIndicator
            if (onLoadMoreTop != null && topBusy && firstRowVisible) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = topPadding)) {
                    loadMore(state.top) { if (controller.retryLoadMore(Edge.TOP)) onLoadMoreTop() }
                }
            }
        }
    }

    if (onRefresh == null) {
        Box(modifier) { body() }
    } else {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { if (controller.beginRefresh()) onRefresh() },
            modifier = modifier,
        ) { body() }
    }
}

@Composable
private fun Pullable(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().scrollable(rememberScrollableState { 0f }, Orientation.Vertical)) { content() }
}
