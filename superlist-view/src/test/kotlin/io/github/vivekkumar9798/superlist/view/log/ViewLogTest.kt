package io.github.vivekkumar9798.superlist.view.log

import androidx.recyclerview.widget.ItemTouchHelper
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.expansion.ExpansionState
import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.log.SuperListLogger
import io.github.vivekkumar9798.superlist.view.Row
import io.github.vivekkumar9798.superlist.view.RowBinding
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.expansion.ExpandableAdapter
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.inflateRow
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
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class ViewLogTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val events = mutableListOf<SuperListEvent>()
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }

    private fun show() {
        adapter.submitAndWait(rows(1..4))
        list.controller.showItems(isEmpty = false)
        idle()
        events.clear()
    }

    private fun holder(position: Int) = list.recyclerView.findViewHolderForAdapterPosition(position)!!

    @Test fun `click delete and move are logged with the item`() {
        list.logger = SuperListLogger(events::add)
        list.setOnItemClickListener { }
        list.enableSwipeToDismiss { it != 2 }
        list.enableDragToReorder { _, _ -> true }
        show()
        list.recyclerView.rowAt(1).performClick()
        list.swipeCallback!!.onSwiped(holder(0), ItemTouchHelper.START)
        list.swipeCallback!!.onSwiped(holder(2), ItemTouchHelper.START)
        list.dragCallback!!.onMove(list.recyclerView, holder(0), holder(1))
        val expected = listOf(
            SuperListEvent.ItemClicked(1, Row(2)),
            SuperListEvent.ItemDismissed(0, Row(1), accepted = true),
            SuperListEvent.ItemDismissed(2, Row(3), accepted = false),
            SuperListEvent.ItemMoved(0, 1),
        )
        assertEquals(expected, events)
    }

    @Test fun `logger follows a new controller`() {
        list.logger = SuperListLogger(events::add)
        list.controller = SuperListController()
        list.controller.showItems(isEmpty = true)
        assertTrue(events.any { it is SuperListEvent.ContentShown })
    }

    @Test fun `groups are logged`() {
        val groups = ExpandableAdapter<Row, Row, RowBinding, RowBinding>(
            expansion = ExpansionState(),
            groupId = { it.id },
            childrenOf = { listOf(Row(9)) },
            childId = { it.id },
            inflateGroup = { inflater, parent -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
            inflateChild = { inflater, parent -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
            bindGroup = { _, _, _ -> },
            bindChild = { _, _, _ -> },
            onChildClick = { _, _ -> },
        )
        list.setAdapter(groups)
        list.logger = SuperListLogger(events::add)
        groups.submitGroups(rows(1..2))
        list.controller.showItems(isEmpty = false)
        repeat(20) { idle(); Thread.sleep(5) }
        events.clear()
        list.recyclerView.rowAt(0).performClick()
        repeat(20) { idle(); Thread.sleep(5) }
        list.recyclerView.rowAt(1).performClick()
        assertEquals(listOf(SuperListEvent.GroupToggled(1, true), SuperListEvent.ItemClicked(1, Row(9))), events)
    }

    @Test fun `enableLogs prints to logcat and disableLogs stops`() {
        list.setOnItemClickListener { }
        list.enableLogs("MyList")
        show()
        list.recyclerView.rowAt(0).performClick()
        fun clicks() = ShadowLog.getLogsForTag("MyList").count { it.msg.startsWith("Clicked row 0") }
        assertEquals(1, clicks())
        list.disableLogs()
        list.recyclerView.rowAt(0).performClick()
        assertEquals(1, clicks())
    }
}
