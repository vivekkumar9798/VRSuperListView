package io.github.vivekkumar9798.superlist.view.swipe

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SwipeToDismissTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
        it.setOnLoadMoreListener(Edge.BOTTOM) { }
        adapter.submitAndWait(rows(1..3))
        it.controller.showItems(isEmpty = false)
        idle()
    }

    private fun holder(position: Int) =
        checkNotNull(list.recyclerView.findViewHolderForAdapterPosition(position))

    private fun swipeFlags(position: Int) =
        checkNotNull(list.swipeCallback).getMovementFlags(list.recyclerView, holder(position))

    private fun swipe(position: Int) =
        checkNotNull(list.swipeCallback).onSwiped(holder(position), ItemTouchHelper.START)

    @Test fun `only allowed rows can be swiped`() {
        list.enableSwipeToDismiss(canDismiss = { it != 1 }) { true }
        assertNotEquals(0, swipeFlags(0))
        assertEquals(0, swipeFlags(1))
        assertEquals(0, swipeFlags(3))
    }

    @Test fun `dismiss reports the position`() {
        val dismissed = mutableListOf<Int>()
        list.enableSwipeToDismiss { dismissed += it; true }
        swipe(2)
        assertEquals(listOf(2), dismissed)
    }

    @Test fun `declined dismiss restores the row`() {
        val changed = mutableListOf<Int>()
        list.enableSwipeToDismiss { false }
        list.recyclerView.adapter!!.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) {
                changed += positionStart
            }
        })
        swipe(1)
        assertEquals(listOf(1), changed)
    }

    @Test fun `enabling again replaces the callback`() {
        var first = 0
        var second = 0
        list.enableSwipeToDismiss { first++; true }
        val decorations = list.recyclerView.itemDecorationCount
        list.enableSwipeToDismiss { second++; true }
        swipe(0)
        assertEquals(0 to 1, first to second)
        assertEquals(decorations, list.recyclerView.itemDecorationCount)
        list.disableSwipeToDismiss()
        assertNull(list.swipeCallback)
        assertEquals(decorations - 1, list.recyclerView.itemDecorationCount)
    }
}
