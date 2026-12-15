package io.github.vivekkumar9798.superlist.view.layout

import android.view.View
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.view.R
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.jumpTo
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rowAt
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LayoutTypesTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val density = activity.resources.displayMetrics.density
    private var loads = 0
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }

    private fun show(count: Int) {
        adapter.submitAndWait(rows(1..count))
        list.controller.showItems(isEmpty = false)
        idle()
        for (index in 0 until list.recyclerView.childCount) list.recyclerView.getChildAt(index)
    }

    private fun row(position: Int): View = list.recyclerView.rowAt(position)

    @Test fun `horizontal list places rows side by side with gaps`() {
        list.isHorizontal = true
        list.setItemSpacing(horizontalDp = 10f, verticalDp = 0f)
        show(1)
        adapter.submitAndWait(rows(1..2))
        idle()
        list.recyclerView.scrollBy(200, 0)
        idle()
        assertEquals(row(0).top, row(1).top)
        assertEquals((10 * density).toInt(), row(1).left - row(0).right)
    }

    @Test fun `horizontal list loads more at the end`() {
        list.isHorizontal = true
        list.setOnLoadMoreListener(Edge.BOTTOM) { loads++ }
        show(100)
        assertEquals(0, loads)
        list.recyclerView.jumpTo(80)
        idle()
        assertEquals(1, loads)
        assertEquals(LoadMoreState.Loading, list.controller.state.value.bottom)
        list.recyclerView.jumpTo(100)
        assertTrue(row(100).width < list.width)
    }

    @Test fun `swipe is vertical in a horizontal list`() {
        list.isHorizontal = true
        list.enableSwipeToDismiss { true }
        show(3)
        val holder = list.recyclerView.findViewHolderForAdapterPosition(0)!!
        val expected = ItemTouchHelper.Callback.makeMovementFlags(0, ItemTouchHelper.UP or ItemTouchHelper.DOWN)
        assertEquals(expected, list.swipeCallback!!.getMovementFlags(list.recyclerView, holder))
    }

    @Test fun `staggered grid uses columns and a full width loader`() {
        list.spanCount = 2
        list.isStaggered = true
        list.setOnLoadMoreListener(Edge.BOTTOM) { loads++ }
        show(5)
        assertTrue(list.recyclerView.layoutManager is StaggeredGridLayoutManager)
        assertEquals(row(0).top, row(1).top)
        assertNotEquals(row(0).left, row(1).left)
        assertEquals(1, loads)
        assertEquals(list.recyclerView.width, row(5).width)
    }

    @Test fun `staggered gaps are even`() {
        list.spanCount = 2
        list.isStaggered = true
        list.setItemSpacing(horizontalDp = 12f, verticalDp = 8f)
        show(4)
        assertEquals((12 * density).toInt(), row(1).left - row(0).right)
        assertEquals(row(0).width, row(1).width)
        assertEquals((8 * density).toInt(), row(2).top - row(0).bottom)
    }

    @Test fun `switching between every layout keeps the position`() {
        show(100)
        list.recyclerView.jumpTo(50)
        list.spanCount = 2
        list.isStaggered = true
        idle()
        assertNotNull(list.recyclerView.findViewHolderForAdapterPosition(50))
        list.isStaggered = false
        list.isHorizontal = true
        idle()
        list.isHorizontal = false
        list.spanCount = 1
        idle()
        assertTrue(list.recyclerView.getChildAdapterPosition(list.recyclerView.getChildAt(0)) >= 30)
    }

    @Test fun `snap can be turned on and off`() {
        list.isHorizontal = true
        list.isSnapEnabled = true
        assertNotNull(list.recyclerView.onFlingListener)
        list.isSnapEnabled = false
        assertNull(list.recyclerView.onFlingListener)
    }

    @Test fun `drag reports moves between rows only`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        list.setOnLoadMoreListener(Edge.BOTTOM) { }
        list.enableDragToReorder(canDrag = { it != 2 }) { from, to -> moves += from to to; true }
        show(3)
        val callback = list.dragCallback!!
        fun holder(position: Int) = list.recyclerView.findViewHolderForAdapterPosition(position)!!
        assertTrue(callback.onMove(list.recyclerView, holder(0), holder(1)))
        assertEquals(false, callback.onMove(list.recyclerView, holder(0), holder(3)))
        assertEquals(0, callback.getMovementFlags(list.recyclerView, holder(2)))
        assertEquals(0, callback.getMovementFlags(list.recyclerView, holder(3)))
        assertEquals(listOf(0 to 1), moves)
        list.disableDragToReorder()
        assertNull(list.dragCallback)
    }

    @Test fun `scroll bar follows the direction of the list`() {
        val list = VRSuperListView(newActivity())
        fun bars() = list.recyclerView.isVerticalScrollBarEnabled to list.recyclerView.isHorizontalScrollBarEnabled
        assertEquals(true to false, bars())
        list.isHorizontal = true
        assertEquals(false to true, bars())
        list.hideScrollBar()
        assertEquals(false to false, bars())
        list.isHorizontal = false
        assertEquals(false to false, bars())
        list.showScrollBar()
        assertEquals(true to false, bars())
    }

    @Test fun `shadow keeps a chosen clipToPadding`() {
        val attrs = Robolectric.buildAttributeSet().addAttribute(R.attr.vrsl_clipToPadding, "true").build()
        val fromXml = VRSuperListView(newActivity(), attrs)
        fromXml.setItemElevation(4f)
        assertEquals(true, fromXml.recyclerView.clipToPadding)

        val fromCode = VRSuperListView(newActivity())
        fromCode.setItemElevation(4f)
        assertEquals(false, fromCode.recyclerView.clipToPadding)
        fromCode.setItemElevation(0f)
        assertEquals(true, fromCode.recyclerView.clipToPadding)
        fromCode.setListClipToPadding(true)
        fromCode.setItemElevation(4f)
        assertEquals(true, fromCode.recyclerView.clipToPadding)
    }
}
