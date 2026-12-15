package io.github.vivekkumar9798.superlist.model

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
