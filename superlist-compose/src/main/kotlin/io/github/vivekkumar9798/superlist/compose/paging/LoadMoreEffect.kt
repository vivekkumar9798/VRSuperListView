package io.github.vivekkumar9798.superlist.compose.paging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.paging.LoadMoreTrigger
import kotlinx.coroutines.flow.combine

internal data class Viewport(val first: Int, val last: Int, val laidOut: Int)

internal enum class LoadMoreKey { Footer }

internal val LoadMoreState.hasIndicator: Boolean
    get() = this == LoadMoreState.Loading || this is LoadMoreState.Failed

@Composable
internal fun LoadMoreEffect(
    edge: Edge,
    controller: SuperListController,
    threshold: Int,
    itemCount: Int,
    footerCount: Int,
    enabled: Boolean,
    onLoadMore: (() -> Unit)?,
    viewport: () -> Viewport,
) {
    val trigger = remember(controller, edge) { LoadMoreTrigger(edge, threshold) }
    SideEffect { trigger.threshold = threshold }
    val currentLoadMore by rememberUpdatedState(onLoadMore)
    val currentViewport by rememberUpdatedState(viewport)
    val currentItems by rememberUpdatedState(itemCount)
    val currentFooters by rememberUpdatedState(footerCount)
    if (!enabled || onLoadMore == null) return

    LaunchedEffect(controller, trigger, threshold) {
        val settled = snapshotFlow {
            val items = currentItems
            currentViewport().takeIf { it.laidOut == items + currentFooters }?.let { it to items }
        }
        combine(settled, controller.state) { view, state -> view to state.generation }.collect { (view, generation) ->
            val (visible, total) = view ?: return@collect
            val first = visible.first.coerceAtMost(total - 1)
            val last = visible.last.coerceAtMost(total - 1)
            if (trigger.shouldLoad(first, last, total, generation) && controller.tryLoadMore(edge)) {
                trigger.onFired(total, generation)
                currentLoadMore?.invoke()
            }
        }
    }
}
