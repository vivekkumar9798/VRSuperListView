package io.github.vivekkumar9798.superlist

/** An end of the list that can load more items. */
public enum class Edge { TOP, BOTTOM }

/** What fills the list area. */
public sealed interface ContentState {
    /** The first page is loading. */
    public data object Loading : ContentState

    /** There are items to show. */
    public data object Content : ContentState

    /** Loading worked, but there is nothing to show. */
    public data object Empty : ContentState

    /** The first page could not be loaded. */
    public data class Error(public val cause: Throwable?) : ContentState
}

/** What one [Edge] of the list is doing. */
public sealed interface LoadMoreState {
    /** Ready to load when the user gets close. */
    public data object Idle : LoadMoreState

    /** A page is loading. */
    public data object Loading : LoadMoreState

    /** The last load failed. Only a retry loads again. */
    public data class Failed(public val cause: Throwable?) : LoadMoreState

    /** There are no more items in this direction. */
    public data object EndReached : LoadMoreState
}

/**
 * Everything the UI needs to draw the list, apart from the items themselves.
 *
 * @property isRefreshing a pull-to-refresh is running; existing rows stay visible.
 * @property generation goes up whenever a first load or refresh finishes.
 */
public data class SuperListState(
    public val content: ContentState = ContentState.Loading,
    public val isRefreshing: Boolean = false,
    public val top: LoadMoreState = LoadMoreState.Idle,
    public val bottom: LoadMoreState = LoadMoreState.Idle,
    public val generation: Int = 0,
) {
    /** The load-more state of [edge]. */
    public fun edge(edge: Edge): LoadMoreState = when (edge) {
        Edge.TOP -> top
        Edge.BOTTOM -> bottom
    }

    internal fun withEdge(edge: Edge, value: LoadMoreState): SuperListState = when (edge) {
        Edge.TOP -> copy(top = value)
        Edge.BOTTOM -> copy(bottom = value)
    }
}
