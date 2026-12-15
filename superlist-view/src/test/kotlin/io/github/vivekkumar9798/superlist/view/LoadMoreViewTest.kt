package io.github.vivekkumar9798.superlist.view

import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.vivekkumar9798.superlist.model.Edge.BOTTOM
import io.github.vivekkumar9798.superlist.model.Edge.TOP
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LoadMoreViewTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private var calls = 0

    private fun list(stackFromEnd: Boolean = false): VRSuperListView {
        val attrs = Robolectric.buildAttributeSet()
            .addAttribute(R.attr.vrsl_stackFromEnd, stackFromEnd.toString()).build()
        return VRSuperListView(activity, attrs).also {
            it.setAdapter(adapter)
            activity.setContentView(it)
            idle()
        }
    }

    private fun VRSuperListView.showRows(range: IntRange) {
        adapter.submitAndWait(rows(range))
        controller.showItems(isEmpty = false)
        idle()
    }

    private fun VRSuperListView.toEnd() {
        recyclerView.jumpTo(adapter.itemCount - 1)
        recyclerView.scrollBy(0, 10_000)
        idle()
    }

    private val VRSuperListView.totalRows get() = recyclerView.adapter!!.itemCount

    @Test fun `loads near the bottom once`() {
        val list = list()
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..50)
        assertEquals(0, calls)
        list.toEnd()
        list.toEnd()
        assertEquals(1, calls)
        assertEquals(51, list.totalRows)
    }

    @Test fun `short first page loads more`() {
        val list = list()
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..3)
        assertEquals(1, calls)
    }

    @Test fun `does not loop before rows arrive`() {
        val list = list()
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..50)
        list.toEnd()
        list.controller.loadMoreSucceeded(BOTTOM, addedCount = 10)
        list.toEnd()
        assertEquals(1, calls)
        adapter.submitAndWait(rows(1..60))
        list.toEnd()
        assertEquals(2, calls)
    }

    @Test fun `failure shows retry`() {
        val list = list()
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..50)
        list.toEnd()
        list.controller.loadMoreFailed(BOTTOM)
        list.toEnd()
        assertEquals(1, calls)
        val retry = list.recyclerView.rowAt(50).findViewById<View>(R.id.vrsl_retry)
        assertTrue(retry.isShown)
        retry.performClick()
        idle()
        assertEquals(2, calls)
        assertEquals(LoadMoreState.Loading, list.controller.state.value.bottom)
    }

    @Test fun `end reached hides footer`() {
        val list = list()
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..50)
        list.toEnd()
        list.controller.loadMoreSucceeded(BOTTOM, addedCount = 0)
        list.toEnd()
        assertEquals(50, list.totalRows)
        assertEquals(1, calls)
    }

    @Test fun `prepend keeps the row in place`() {
        val list = list(stackFromEnd = true)
        list.setOnLoadMoreListener(TOP) { calls++ }
        list.showRows(101..150)
        assertEquals(0, calls)
        val manager = list.recyclerView.layoutManager as LinearLayoutManager
        assertEquals(49, manager.findLastVisibleItemPosition())
        list.recyclerView.jumpTo(5)
        assertEquals(1, calls)
        val top = list.recyclerView.rowAt(5).top
        adapter.submitAndWait(rows(81..150))
        list.controller.loadMoreSucceeded(TOP, addedCount = 20)
        idle()
        assertEquals(top, list.recyclerView.rowAt(25).top)
    }

    @Test fun `top indicator floats over the rows`() {
        val list = list(stackFromEnd = true)
        list.setOnLoadMoreListener(TOP) { calls++ }
        list.showRows(1..50)
        list.recyclerView.jumpTo(0)
        assertEquals(50, list.totalRows)
        assertTrue(list.findViewById<View>(R.id.vrsl_progress).isShown)
        list.controller.loadMoreFailed(TOP); idle()
        list.findViewById<View>(R.id.vrsl_retry).performClick()
        assertEquals(2, calls)
        list.controller.loadMoreSucceeded(TOP, addedCount = 0); idle()
        assertFalse(list.findViewById<View>(R.id.vrsl_progress).isShown)
    }

    @Test fun `footer spans the grid`() {
        val list = list()
        list.spanCount = 3
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..9)
        val grid = list.recyclerView.layoutManager as GridLayoutManager
        assertEquals(10, list.totalRows)
        assertEquals(3, grid.spanSizeLookup.getSpanSize(9))
        assertEquals(1, grid.spanSizeLookup.getSpanSize(8))
    }

    @Test fun `no listener means no loading`() {
        val list = list()
        list.showRows(1..50)
        list.toEnd()
        assertEquals(LoadMoreState.Idle, list.controller.state.value.bottom)
    }

    @Test fun `threshold controls how early it loads`() {
        val list = list()
        list.loadMoreThreshold = 45
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..50)
        assertEquals(1, calls)
    }

    @Test fun `a new page does not lay out the screen again`() {
        val list = list()
        list.showRows(1..50)
        var layouts = 0
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> layouts++ }
        adapter.submitAndWait(rows(1..70))
        idle()
        assertEquals(0, layouts)
        list.recyclerView.jumpTo(69)
    }

    @Test fun `top indicator waits until the first row is visible`() {
        val list = list(stackFromEnd = true)
        list.setOnLoadMoreListener(TOP) { calls++ }
        list.showRows(1..50)
        list.recyclerView.jumpTo(15)
        assertEquals(LoadMoreState.Loading, list.controller.state.value.top)
        assertFalse(list.findViewById<View>(R.id.vrsl_progress)?.isShown == true)
        list.recyclerView.jumpTo(0)
        assertTrue(list.findViewById<View>(R.id.vrsl_progress).isShown)
        list.recyclerView.jumpTo(30)
        assertFalse(list.findViewById<View>(R.id.vrsl_progress).isShown)
    }

    @Test fun `an empty page with more to come loads the next one`() {
        val list = list()
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        list.showRows(1..3)
        list.controller.loadMoreSucceeded(BOTTOM, addedCount = 0, endReached = false)
        repeat(3) { idle() }
        assertEquals(2, calls)
    }
}
