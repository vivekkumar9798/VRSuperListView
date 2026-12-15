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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.vivekkumar9798.superlist.compose.paging.hasIndicator
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.SuperListState
import kotlinx.coroutines.delay

private const val WAIT_FOR_ROWS_MILLIS = 300L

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
    callbacks: ListCallbacks,
    slots: ListSlots,
    list: @Composable () -> Unit,
) {
    val onRefresh = callbacks.onRefresh
    val onRetry = callbacks.onRetry
    val onLoadMoreTop = callbacks.onLoadMoreTop
    var isFirst by remember(controller) { mutableStateOf(true) }
    LaunchedEffect(controller, isEmpty) {
        if (isFirst && isEmpty) delay(WAIT_FOR_ROWS_MILLIS)
        isFirst = false
        controller.itemsChanged(isEmpty)
    }

    val body: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            when (val content = state.content) {
                ContentState.Loading -> slots.loading()
                ContentState.Content -> if (!isEmpty) list()
                ContentState.Empty -> Pullable { slots.empty() }
                is ContentState.Error -> Pullable {
                    slots.error(content.cause) {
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
                    slots.loadMore(state.top) { if (controller.retryLoadMore(Edge.TOP)) onLoadMoreTop() }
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
