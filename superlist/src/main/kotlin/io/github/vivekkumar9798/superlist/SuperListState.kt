package io.github.vivekkumar9798.superlist

public enum class Edge { TOP, BOTTOM }

public sealed interface ContentState {
    public data object Loading : ContentState

    public data object Content : ContentState

    public data object Empty : ContentState

    public data class Error(public val cause: Throwable?) : ContentState
}

public sealed interface LoadMoreState {
    public data object Idle : LoadMoreState

    public data object Loading : LoadMoreState

    public data class Failed(public val cause: Throwable?) : LoadMoreState

    public data object EndReached : LoadMoreState
}

public data class SuperListState(
    public val content: ContentState = ContentState.Loading,
    public val isRefreshing: Boolean = false,
    public val top: LoadMoreState = LoadMoreState.Idle,
    public val bottom: LoadMoreState = LoadMoreState.Idle,
    public val generation: Int = 0,
) {
    public fun edge(edge: Edge): LoadMoreState = when (edge) {
        Edge.TOP -> top
        Edge.BOTTOM -> bottom
    }

    internal fun withEdge(edge: Edge, value: LoadMoreState): SuperListState = when (edge) {
        Edge.TOP -> copy(top = value)
        Edge.BOTTOM -> copy(bottom = value)
    }
}
