package io.github.vivekkumar9798.superlist

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the state of one list. Keep it in a ViewModel, give it to `VRSuperListView` or
 * `VRSuperList`, and tell it how your loads went. It never holds the items.
 *
 * Every function is safe to call from any thread.
 */
public class SuperListController(initial: SuperListState = SuperListState()) {
    private val mutableState = MutableStateFlow(initial)

    /** The current state. */
    public val state: StateFlow<SuperListState> = mutableState.asStateFlow()

    /** Shows the full-size loading view, for a first load or a retry after an error. */
    public fun showLoading() {
        change { SuperListState(content = ContentState.Loading, generation = it.generation) }
    }

    /** A first load or refresh worked. Both edges can load again. */
    public fun showItems(isEmpty: Boolean) {
        change { SuperListState(content = contentFor(isEmpty), generation = it.generation + 1) }
    }

    /**
     * A first load or refresh failed. If rows are on screen they stay, and only the refresh
     * spinner stops; otherwise the error view is shown.
     */
    public fun showError(cause: Throwable? = null) {
        change {
            it.copy(
                content = if (it.content == ContentState.Content) it.content else ContentState.Error(cause),
                isRefreshing = false,
                generation = it.generation + 1,
            )
        }
    }

    /** Items were added or removed outside a load. Switches between content and empty. */
    public fun itemsChanged(isEmpty: Boolean) {
        change {
            if (it.content == ContentState.Content || it.content == ContentState.Empty) {
                it.copy(content = contentFor(isEmpty))
            } else {
                null
            }
        }
    }

    /**
     * Starts a refresh. Returns false if a first load or refresh is already running.
     *
     * Cancel any load-more you have running: its edge goes back to idle and its result is ignored.
     */
    public fun beginRefresh(): Boolean = change {
        if (it.isRefreshing || it.content == ContentState.Loading) {
            null
        } else {
            it.copy(isRefreshing = true, top = it.top.cancelled(), bottom = it.bottom.cancelled())
        }
    }

    /**
     * Starts loading more at [edge]. Returns true only if the caller should load now, so
     * overlapping calls load once.
     */
    public fun tryLoadMore(edge: Edge): Boolean = change {
        val ready = it.content == ContentState.Content && !it.isRefreshing && it.edge(edge) == LoadMoreState.Idle
        if (ready) it.withEdge(edge, LoadMoreState.Loading) else null
    }

    /** Starts loading again after a failure at [edge]. Returns true if the caller should load now. */
    public fun retryLoadMore(edge: Edge): Boolean = change {
        val ready = !it.isRefreshing && it.edge(edge) is LoadMoreState.Failed
        if (ready) it.withEdge(edge, LoadMoreState.Loading) else null
    }

    /**
     * A load-more at [edge] worked and added [addedCount] items. Adding none means the end was
     * reached, unless [endReached] says otherwise.
     */
    public fun loadMoreSucceeded(edge: Edge, addedCount: Int, endReached: Boolean = addedCount == 0) {
        finishLoadMore(edge, if (endReached) LoadMoreState.EndReached else LoadMoreState.Idle)
    }

    /** A load-more at [edge] failed. The list offers a retry. */
    public fun loadMoreFailed(edge: Edge, cause: Throwable? = null) {
        finishLoadMore(edge, LoadMoreState.Failed(cause))
    }

    private fun finishLoadMore(edge: Edge, result: LoadMoreState) {
        change { if (it.edge(edge) == LoadMoreState.Loading) it.withEdge(edge, result) else null }
    }

    private fun contentFor(isEmpty: Boolean) = if (isEmpty) ContentState.Empty else ContentState.Content

    private fun LoadMoreState.cancelled() = if (this == LoadMoreState.Loading) LoadMoreState.Idle else this

    /** Applies [transform] atomically. A null result leaves the state alone and returns false. */
    private inline fun change(transform: (SuperListState) -> SuperListState?): Boolean {
        while (true) {
            val current = mutableState.value
            val next = transform(current) ?: return false
            if (mutableState.compareAndSet(current, next)) return true
        }
    }
}
