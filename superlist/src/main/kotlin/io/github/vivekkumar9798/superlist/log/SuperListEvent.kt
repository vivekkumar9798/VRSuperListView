package io.github.vivekkumar9798.superlist.log

import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge

public sealed interface SuperListEvent {

    public data class ItemClicked(val position: Int, val item: Any? = null) : SuperListEvent {
        override fun toString(): String = "Clicked row $position${item.described()}"
    }

    public data class ItemDismissed(
        val position: Int,
        val item: Any? = null,
        val accepted: Boolean,
    ) : SuperListEvent {
        override fun toString(): String =
            (if (accepted) "Deleted row $position" else "Delete declined for row $position") + item.described()
    }

    public data class ItemMoved(val from: Int, val to: Int) : SuperListEvent {
        override fun toString(): String = "Moved row $from to $to"
    }

    public data class GroupToggled(val groupId: Any, val expanded: Boolean) : SuperListEvent {
        override fun toString(): String = "${if (expanded) "Opened" else "Closed"} group $groupId"
    }

    public data class ContentShown(val content: ContentState) : SuperListEvent {
        override fun toString(): String = "Showing $content"
    }

    public data class LoadFailed(val cause: Throwable?) : SuperListEvent {
        override fun toString(): String = "Load failed: $cause"
    }

    public data object RefreshStarted : SuperListEvent {
        override fun toString(): String = "Refresh started"
    }

    public data class LoadMoreStarted(val edge: Edge) : SuperListEvent {
        override fun toString(): String = "Page started at $edge"
    }

    public data class LoadMoreSucceeded(
        val edge: Edge,
        val addedCount: Int,
        val endReached: Boolean,
    ) : SuperListEvent {
        override fun toString(): String =
            "Page loaded at $edge: $addedCount rows${if (endReached) ", end reached" else ""}"
    }

    public data class LoadMoreFailed(val edge: Edge, val cause: Throwable?) : SuperListEvent {
        override fun toString(): String = "Page failed at $edge: $cause"
    }
}

private fun Any?.described() = if (this == null) "" else ": $this"
