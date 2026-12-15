package io.github.vivekkumar9798.superlist.view.reorder

import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.log.SuperListLogger
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DragAndGridTest {
    private val activity = newActivity()
    private val list = VRSuperListView(activity).also(activity::setContentView)

    private class CountingAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        var asked = 0

        override fun getItemCount(): Int {
            asked++
            return 3000
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            object : RecyclerView.ViewHolder(TextView(parent.context).apply { height = 60 }) {}

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }

    @Test fun `one drag step moves once while the new list is on its way`() {
        val adapter = rowAdapter()
        list.setAdapter(adapter)
        adapter.submitAndWait(rows(1..5))
        list.controller.showItems(isEmpty = false)
        idle()
        val moves = mutableListOf<Pair<Int, Int>>()
        list.enableDragToReorder { from, to -> moves.add(from to to) }
        fun step(from: Int, to: Int) = list.dragCallback!!.onMove(
            list.recyclerView,
            list.recyclerView.findViewHolderForAdapterPosition(from)!!,
            list.recyclerView.findViewHolderForAdapterPosition(to)!!,
        )
        step(1, 2)
        step(1, 2)
        assertEquals(listOf(1 to 2), moves)
        adapter.submitAndWait(rows(1..5).toMutableList().apply { add(2, removeAt(1)) })
        repeat(3) { idle() }
        step(2, 3)
        assertEquals(listOf(1 to 2, 2 to 3), moves)
    }

    @Test fun `grid scroll cost does not grow with the list`() {
        val adapter = CountingAdapter()
        list.setItemSpacing(8f, 8f)
        list.spanCount = 2
        list.setAdapter(adapter)
        list.controller.showItems(isEmpty = false)
        idle()
        list.recyclerView.scrollToPosition(2000)
        repeat(3) { idle() }
        adapter.asked = 0
        list.recyclerView.scrollBy(0, 130)
        assertTrue("asked ${adapter.asked}", adapter.asked < 1000)
    }

    @Test fun `row background is reused while the style stays the same`() {
        val adapter = rowAdapter()
        list.setItemCornerRadius(8f)
        list.setAdapter(adapter)
        adapter.submitAndWait(rows(1..60))
        list.controller.showItems(isEmpty = false)
        idle()
        val row = list.recyclerView.getChildAt(0)
        val background = row.background
        list.recyclerView.scrollBy(0, row.height + 1)
        list.recyclerView.scrollBy(0, -row.height - 1)
        assertSame(row, list.recyclerView.getChildAt(0))
        assertSame(background, row.background)
    }

    @Test fun `a replaced controller lets go of the logger`() {
        val first = list.controller
        list.logger = SuperListLogger { }
        list.controller = SuperListController()
        assertNull(first.logger)
    }

    @Test fun `disableLogs keeps a logger set on the controller`() {
        val own = SuperListLogger { }
        list.controller.logger = own
        list.disableLogs()
        assertSame(own, list.controller.logger)
    }
}
