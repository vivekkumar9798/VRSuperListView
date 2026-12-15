package io.github.vivekkumar9798.superlist.model

public sealed interface LoadMoreState {
    public data object Idle : LoadMoreState

    public data object Loading : LoadMoreState

    public data class Failed(public val cause: Throwable?) : LoadMoreState

    public data object EndReached : LoadMoreState
}
