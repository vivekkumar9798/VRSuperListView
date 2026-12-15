package io.github.vivekkumar9798.superlist.controller

import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.Edge.BOTTOM
import io.github.vivekkumar9798.superlist.model.Edge.TOP
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.model.SuperListState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperListControllerTest {
    private val controller = SuperListController()
    private val s get() = controller.state.value
    private val boom = RuntimeException("boom")

    @Test fun `showItems picks content or empty`() {
        controller.showItems(isEmpty = false)
        assertEquals(ContentState.Content, s.content)
        controller.showItems(isEmpty = true)
        assertEquals(ContentState.Empty, s.content)
    }

    @Test fun `loadMore is blocked outside content`() {
        assertFalse(controller.tryLoadMore(BOTTOM))
        controller.showError(boom)
        assertFalse(controller.tryLoadMore(BOTTOM))
        controller.showItems(isEmpty = true)
        assertFalse(controller.tryLoadMore(BOTTOM))
        controller.showItems(isEmpty = false)
        controller.beginRefresh()
        assertFalse(controller.tryLoadMore(BOTTOM))
    }

    @Test fun `second loadMore is ignored`() {
        controller.showItems(isEmpty = false)
        assertTrue(controller.tryLoadMore(BOTTOM))
        assertFalse(controller.tryLoadMore(BOTTOM))
        assertTrue(controller.tryLoadMore(TOP))
    }

    @Test fun `concurrent calls fire once`() = runBlocking {
        controller.showItems(isEmpty = false)
        val fired = List(100) { async(Dispatchers.Default) { controller.tryLoadMore(BOTTOM) } }.awaitAll()
        assertEquals(1, fired.count { it })
    }

    @Test fun `failure needs explicit retry`() {
        controller.showItems(isEmpty = false)
        controller.tryLoadMore(BOTTOM)
        controller.loadMoreFailed(BOTTOM, boom)
        assertEquals(LoadMoreState.Failed(boom), s.bottom)
        assertFalse(controller.tryLoadMore(BOTTOM))
        assertTrue(controller.retryLoadMore(BOTTOM))
        assertEquals(LoadMoreState.Loading, s.bottom)
        assertFalse(controller.retryLoadMore(BOTTOM))
    }

    @Test fun `adding nothing ends the edge`() {
        controller.showItems(isEmpty = false)
        controller.tryLoadMore(BOTTOM)
        controller.loadMoreSucceeded(BOTTOM, addedCount = 5)
        assertEquals(LoadMoreState.Idle, s.bottom)
        controller.tryLoadMore(BOTTOM)
        controller.loadMoreSucceeded(BOTTOM, addedCount = 0)
        assertEquals(LoadMoreState.EndReached, s.bottom)
        assertFalse(controller.tryLoadMore(BOTTOM))
    }

    @Test fun `refresh success resets edges`() {
        controller.showItems(isEmpty = false)
        for (edge in Edge.entries) {
            controller.tryLoadMore(edge)
            controller.loadMoreSucceeded(edge, addedCount = 3, endReached = true)
        }
        val before = s.generation
        assertTrue(controller.beginRefresh())
        controller.showItems(isEmpty = false)
        assertEquals(SuperListState(ContentState.Content, generation = before + 1), s)
    }

    @Test fun `failed refresh keeps rows`() {
        controller.showItems(isEmpty = false)
        controller.beginRefresh()
        controller.showError(boom)
        assertEquals(ContentState.Content, s.content)
        assertFalse(s.isRefreshing)
    }

    @Test fun `edge can load again after refresh cancelled it and failed`() {
        controller.showItems(isEmpty = false)
        controller.tryLoadMore(BOTTOM)
        val before = s.generation
        controller.beginRefresh()
        controller.showError(boom)
        assertEquals(LoadMoreState.Idle, s.bottom)
        assertEquals(before + 1, s.generation)
    }

    @Test fun `first load error shows error`() {
        controller.showError(boom)
        assertEquals(ContentState.Error(boom), s.content)
        controller.showLoading()
        assertEquals(ContentState.Loading, s.content)
    }

    @Test fun `refresh is blocked while busy`() {
        assertFalse(controller.beginRefresh())
        controller.showItems(isEmpty = false)
        assertTrue(controller.beginRefresh())
        assertFalse(controller.beginRefresh())
    }

    @Test fun `late result is ignored`() {
        controller.showItems(isEmpty = false)
        controller.tryLoadMore(BOTTOM)
        controller.beginRefresh()
        controller.showItems(isEmpty = false)
        controller.loadMoreSucceeded(BOTTOM, addedCount = 0)
        controller.loadMoreFailed(BOTTOM, boom)
        assertEquals(LoadMoreState.Idle, s.bottom)
    }

    @Test fun `itemsChanged only moves between content and empty`() {
        controller.itemsChanged(isEmpty = true)
        assertEquals(ContentState.Loading, s.content)
        controller.showItems(isEmpty = false)
        controller.itemsChanged(isEmpty = true)
        assertEquals(ContentState.Empty, s.content)
        controller.itemsChanged(isEmpty = false)
        assertEquals(ContentState.Content, s.content)
    }
}
