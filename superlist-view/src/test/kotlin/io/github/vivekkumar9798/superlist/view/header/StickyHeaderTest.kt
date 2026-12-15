package io.github.vivekkumar9798.superlist.view.header

import android.os.SystemClock
import android.view.MotionEvent
import android.widget.TextView
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rowAt
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StickyHeaderTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }
    private val pinned get() = (list.stickyHeaderView as TextView?)?.text?.toString()
    private val rowHeight get() = list.recyclerView.getChildAt(0).height

    @Before fun setUp() {
        list.setStickyHeader { it % 10 == 0 }
        adapter.submitAndWait(rows(1..100))
        list.controller.showItems(isEmpty = false)
        repeat(3) { idle() }
    }

    private fun scroll(dy: Int) {
        list.recyclerView.scrollBy(0, dy)
        repeat(2) { idle() }
    }

    @Test fun `nothing is pinned at the top`() = assertNull(pinned)

    @Test fun `header stays and then changes`() {
        scroll(rowHeight * 3)
        assertEquals("Row 1", pinned)
        scroll(rowHeight * 8)
        assertEquals("Row 11", pinned)
        scroll(-rowHeight * 5)
        assertEquals("Row 1", pinned)
        scroll(-rowHeight * 20)
        assertNull(pinned)
    }

    @Test fun `next header pushes the pinned one out`() {
        scroll(rowHeight * 9 + rowHeight / 2)
        assertEquals("Row 1", pinned)
        assertEquals(list.recyclerView.rowAt(10).top - rowHeight, list.stickyHeaderView!!.translationY.toInt())
    }

    @Test fun `pinned header follows data changes`() {
        scroll(rowHeight * 3)
        adapter.submitAndWait(rows(1..100).map { if (it.id == 1) it.copy(text = "New") else it })
        repeat(3) { idle() }
        assertEquals("New", pinned)
        adapter.submitAndWait(emptyList())
        repeat(3) { idle() }
        assertNull(pinned)
    }

    @Test fun `tap on the pinned header reports the header`() {
        val clicks = mutableListOf<Int>()
        list.setOnItemClickListener { clicks += it }
        scroll(rowHeight * 3 + 5)
        val now = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            list.dispatchTouchEvent(MotionEvent.obtain(now, now + 10, action, 20f, rowHeight / 2f, 0))
        }
        repeat(3) { idle() }
        assertEquals(listOf(0), clicks)
    }

    @Test fun `can be turned off`() {
        scroll(rowHeight * 3)
        list.setStickyHeader(null)
        assertNull(pinned)
        assertTrue(list.recyclerView.isShown)
    }

    private fun touch(x: Float, y: Float, action: Int, start: Long, time: Long) =
        list.dispatchTouchEvent(MotionEvent.obtain(start, start + time, action, x, y, 0))

    @Test fun `swipe on the pinned header does not delete the hidden row`() {
        val deleted = mutableListOf<Int>()
        list.enableSwipeToDismiss { deleted.add(it) }
        scroll(rowHeight * 3)
        val y = rowHeight / 2f
        val start = SystemClock.uptimeMillis()
        touch(list.width * 0.9f, y, MotionEvent.ACTION_DOWN, start, 0)
        for (step in 1..20) touch(list.width * (0.9f - step * 0.04f), y, MotionEvent.ACTION_MOVE, start, step * 10L)
        touch(list.width * 0.1f, y, MotionEvent.ACTION_UP, start, 210)
        repeat(30) { idle() }
        assertEquals(emptyList<Int>(), deleted)
    }

    @Test fun `scrolling far down a section asks about few rows`() {
        adapter.submitAndWait(rows(1..3000))
        var asked = 0
        list.setStickyHeader {
            asked++
            it == 0
        }
        list.recyclerView.scrollToPosition(2000)
        repeat(3) { idle() }
        scroll(5)
        asked = 0
        repeat(10) { scroll(3) }
        assertTrue("asked $asked", asked < 1000)
        assertEquals("Row 1", pinned)
    }
}
