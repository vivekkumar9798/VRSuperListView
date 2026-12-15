package io.github.vivekkumar9798.superlist.model

public sealed interface ContentState {
    public data object Loading : ContentState

    public data object Content : ContentState

    public data object Empty : ContentState

    public data class Error(public val cause: Throwable?) : ContentState
}
