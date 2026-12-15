package io.github.vivekkumar9798.superlist.controller

import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.log.SuperListLogger
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.model.SuperListState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class SuperListController(initial: SuperListState = SuperListState()) {
    private val mutableState = MutableStateFlow(initial)

    public val state: StateFlow<SuperListState> = mutableState.asStateFlow()

    @Volatile
    public var logger: SuperListLogger? = null

    public fun log(event: SuperListEvent) {
        logger?.log(event)
    }

    public fun showLoading() {
        change { SuperListState(content = ContentState.Loading, generation = it.generation) }
        log(SuperListEvent.ContentShown(ContentState.Loading))
    }

    public fun showItems(isEmpty: Boolean) {
        change { SuperListState(content = contentFor(isEmpty), generation = it.generation + 1) }
        log(SuperListEvent.ContentShown(contentFor(isEmpty)))
    }

    public fun showError(cause: Throwable? = null) {
        change {
            it.copy(
                content = if (it.content == ContentState.Content) it.content else ContentState.Error(cause),
                isRefreshing = false,
                generation = it.generation + 1,
            )
        }
        log(SuperListEvent.LoadFailed(cause))
    }

    public fun itemsChanged(isEmpty: Boolean) {
        val next = contentFor(isEmpty)
        val changed = change {
            val hasLoaded = it.content == ContentState.Content || it.content == ContentState.Empty
            if (hasLoaded && it.content != next) it.copy(content = next) else null
        }
        if (changed) log(SuperListEvent.ContentShown(next))
    }

    public fun beginRefresh(): Boolean = change {
        if (it.isRefreshing || it.content == ContentState.Loading) {
            null
        } else {
            it.copy(isRefreshing = true, top = it.top.cancelled(), bottom = it.bottom.cancelled())
        }
    }.also { if (it) log(SuperListEvent.RefreshStarted) }

    public fun tryLoadMore(edge: Edge): Boolean = change {
        val ready = it.content == ContentState.Content && !it.isRefreshing && it.edge(edge) == LoadMoreState.Idle
        if (ready) it.withEdge(edge, LoadMoreState.Loading) else null
    }.also { if (it) log(SuperListEvent.LoadMoreStarted(edge)) }

    public fun retryLoadMore(edge: Edge): Boolean = change {
        val ready = !it.isRefreshing && it.edge(edge) is LoadMoreState.Failed
        if (ready) it.withEdge(edge, LoadMoreState.Loading) else null
    }.also { if (it) log(SuperListEvent.LoadMoreStarted(edge)) }

    public fun loadMoreSucceeded(edge: Edge, addedCount: Int, endReached: Boolean = addedCount == 0) {
        val result = if (endReached) LoadMoreState.EndReached else LoadMoreState.Idle
        val finished = finishLoadMore(edge, result, askAgain = addedCount == 0 && !endReached)
        if (finished) log(SuperListEvent.LoadMoreSucceeded(edge, addedCount, endReached))
    }

    public fun loadMoreFailed(edge: Edge, cause: Throwable? = null) {
        val finished = finishLoadMore(edge, LoadMoreState.Failed(cause))
        if (finished) log(SuperListEvent.LoadMoreFailed(edge, cause))
    }

    private fun finishLoadMore(edge: Edge, result: LoadMoreState, askAgain: Boolean = false): Boolean = change {
        if (it.edge(edge) == LoadMoreState.Loading) {
            it.withEdge(edge, result).copy(generation = if (askAgain) it.generation + 1 else it.generation)
        } else {
            null
        }
    }

    private fun contentFor(isEmpty: Boolean) = if (isEmpty) ContentState.Empty else ContentState.Content

    private fun LoadMoreState.cancelled() = if (this == LoadMoreState.Loading) LoadMoreState.Idle else this

    private inline fun change(transform: (SuperListState) -> SuperListState?): Boolean {
        while (true) {
            val current = mutableState.value
            val next = transform(current) ?: return false
            if (mutableState.compareAndSet(current, next)) return true
        }
    }
}
