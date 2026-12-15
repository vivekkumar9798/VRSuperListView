package io.github.vivekkumar9798.superlist.view.layout

import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ScrollView
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rowAt
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WrapContentTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val list = VRSuperListView(activity)

    private fun start(root: ViewGroup, width: Int = MATCH_PARENT) {
        root.addView(list, ViewGroup.LayoutParams(width, WRAP_CONTENT))
        activity.setContentView(root)
        list.setAdapter(adapter)
    }

    private fun show(count: Int) {
        adapter.submitAndWait(rows(1..count))
        list.controller.showItems(isEmpty = count == 0)
        repeat(30) { idle() }
    }

    private fun rowHeight() = list.recyclerView.rowAt(0).height

    @Test fun `height follows the rows`() {
        start(FrameLayout(activity))
        show(2)
        assertEquals(rowHeight() * 2, list.height)
        show(3)
        assertEquals(rowHeight() * 3, list.height)
        show(1)
        assertEquals(rowHeight(), list.height)
    }

    @Test fun `height stops at the parent and the list scrolls`() {
        val root = FrameLayout(activity)
        start(root)
        show(100)
        assertEquals(root.height, list.height)
        assertTrue(list.recyclerView.canScrollVertically(1))
        assertTrue(list.recyclerView.childCount < 40)
    }

    @Test fun `horizontal list is as tall as a row`() {
        list.isHorizontal = true
        start(FrameLayout(activity))
        show(3)
        assertTrue(rowHeight() > 0)
        assertEquals(rowHeight(), list.height)
    }

    @Test fun `padding is counted`() {
        list.setPadding(0, 10, 0, 20)
        start(FrameLayout(activity))
        show(2)
        assertEquals(rowHeight() * 2 + 30, list.height)
    }

    @Test fun `width can wrap`() {
        val root = FrameLayout(activity)
        start(root, width = WRAP_CONTENT)
        show(2)
        assertTrue(list.width in 1..root.width)
        assertEquals(rowHeight() * 2, list.height)
    }

    @Test fun `loading and empty states are visible`() {
        start(FrameLayout(activity))
        repeat(5) { idle() }
        assertTrue(list.height > 0)
        show(0)
        assertTrue(list.height > 0)
    }

    @Test fun `all rows fit inside a scroll view`() {
        start(ScrollView(activity))
        show(30)
        assertEquals(rowHeight() * 30, list.height)
    }

    @Test fun `a list with a set size keeps it`() {
        activity.setContentView(list, ViewGroup.LayoutParams(MATCH_PARENT, 200))
        list.setAdapter(adapter)
        show(1)
        assertEquals(200, list.height)
        assertTrue(list.recyclerView.hasFixedSize())
        assertEquals(View.VISIBLE, list.recyclerView.visibility)
    }
}
