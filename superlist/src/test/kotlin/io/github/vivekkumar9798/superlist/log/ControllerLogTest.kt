package io.github.vivekkumar9798.superlist.log

import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControllerLogTest {
    private val events = mutableListOf<SuperListEvent>()
    private val controller = SuperListController().apply { logger = SuperListLogger(events::add) }
    private val failure = IOException("offline")

    @Test fun `a full load is logged in order`() {
        controller.showItems(isEmpty = false)
        controller.tryLoadMore(Edge.BOTTOM)
        controller.loadMoreFailed(Edge.BOTTOM, failure)
        controller.retryLoadMore(Edge.BOTTOM)
        controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = 20)
        controller.beginRefresh()
        controller.showError(failure)
        val expected = listOf(
            SuperListEvent.ContentShown(ContentState.Content),
            SuperListEvent.LoadMoreStarted(Edge.BOTTOM),
            SuperListEvent.LoadMoreFailed(Edge.BOTTOM, failure),
            SuperListEvent.LoadMoreStarted(Edge.BOTTOM),
            SuperListEvent.LoadMoreSucceeded(Edge.BOTTOM, addedCount = 20, endReached = false),
            SuperListEvent.RefreshStarted,
            SuperListEvent.LoadFailed(failure),
        )
        assertEquals(expected, events)
    }

    @Test fun `ignored calls are not logged`() {
        controller.tryLoadMore(Edge.BOTTOM)
        controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = 5)
        controller.retryLoadMore(Edge.TOP)
        assertTrue(events.isEmpty())
    }

    @Test fun `messages are readable`() {
        assertEquals("Clicked row 3: Tap repair", SuperListEvent.ItemClicked(3, "Tap repair").toString())
        assertEquals("Deleted row 2: Tap repair", SuperListEvent.ItemDismissed(2, "Tap repair", accepted = true).toString())
        assertEquals("Delete declined for row 2: Tap repair", SuperListEvent.ItemDismissed(2, "Tap repair", accepted = false).toString())
        assertEquals("Moved row 1 to 4", SuperListEvent.ItemMoved(1, 4).toString())
        assertEquals("Opened group 7", SuperListEvent.GroupToggled(7, expanded = true).toString())
        assertEquals("Page failed at BOTTOM: java.io.IOException: offline", SuperListEvent.LoadMoreFailed(Edge.BOTTOM, failure).toString())
    }
}
