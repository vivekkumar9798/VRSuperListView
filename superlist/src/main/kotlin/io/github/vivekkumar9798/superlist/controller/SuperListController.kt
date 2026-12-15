package io.github.vivekkumar9798.superlist.controller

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

    public fun showLoading() {
        change { SuperListState(content = ContentState.Loading, generation = it.generation) }
    }

    public fun showItems(isEmpty: Boolean) {
        change { SuperListState(content = contentFor(isEmpty), generation = it.generation + 1) }
    }

    public fun showError(cause: Throwable? = null) {
        change {
            it.copy(
                content = if (it.content == ContentState.Content) it.content else ContentState.Error(cause),
                isRefreshing = false,
                generation = it.generation + 1,
            )
        }
    }

    public fun itemsChanged(isEmpty: Boolean) {
        change {
            if (it.content == ContentState.Content || it.content == ContentState.Empty) {
                it.copy(content = contentFor(isEmpty))
            } else {
                null
            }
        }
    }

    public fun beginRefresh(): Boolean = change {
        if (it.isRefreshing || it.content == ContentState.Loading) {
            null
        } else {
            it.copy(isRefreshing = true, top = it.top.cancelled(), bottom = it.bottom.cancelled())
        }
    }

    public fun tryLoadMore(edge: Edge): Boolean = change {
        val ready = it.content == ContentState.Content && !it.isRefreshing && it.edge(edge) == LoadMoreState.Idle
        if (ready) it.withEdge(edge, LoadMoreState.Loading) else null
    }

    public fun retryLoadMore(edge: Edge): Boolean = change {
        val ready = !it.isRefreshing && it.edge(edge) is LoadMoreState.Failed
        if (ready) it.withEdge(edge, LoadMoreState.Loading) else null
    }

    public fun loadMoreSucceeded(edge: Edge, addedCount: Int, endReached: Boolean = addedCount == 0) {
        finishLoadMore(edge, if (endReached) LoadMoreState.EndReached else LoadMoreState.Idle)
    }

    public fun loadMoreFailed(edge: Edge, cause: Throwable? = null) {
        finishLoadMore(edge, LoadMoreState.Failed(cause))
    }

    private fun finishLoadMore(edge: Edge, result: LoadMoreState) {
        change { if (it.edge(edge) == LoadMoreState.Loading) it.withEdge(edge, result) else null }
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
