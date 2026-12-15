package io.github.vivekkumar9798.superlist.view.accessibility

import android.content.Context
import android.view.View
import android.view.accessibility.AccessibilityManager
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rowAt
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RowActionsTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private lateinit var list: VRSuperListView

    @Before fun setUp() {
        shadowOf(activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager).setEnabled(true)
        list = VRSuperListView(activity)
        activity.setContentView(list)
        list.setAdapter(adapter)
        adapter.submitAndWait(rows(1..3))
        list.controller.showItems(isEmpty = false)
        repeat(3) { idle() }
    }

    private fun View.actions() = createAccessibilityNodeInfo().actionList.filter { it.label != null }

    private fun labels(position: Int) = list.recyclerView.rowAt(position).actions().map { it.label.toString() }

    private fun run(position: Int, label: String) {
        val row = list.recyclerView.rowAt(position)
        row.performAccessibilityAction(row.actions().single { it.label == label }.id, null)
    }

    @Test fun `rows have no extra actions by default`() = assertEquals(emptyList<String>(), labels(0))

    @Test fun `a row can be removed without a swipe`() {
        val removed = mutableListOf<Int>()
        list.enableSwipeToDismiss(canDismiss = { it != 0 }) { removed.add(it) }
        assertEquals(emptyList<String>(), labels(0))
        assertEquals(listOf("Remove"), labels(1))
        run(1, "Remove")
        assertEquals(listOf(1), removed)
        list.disableSwipeToDismiss()
        assertEquals(emptyList<String>(), labels(1))
    }

    @Test fun `rows can be moved without a drag`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        list.enableDragToReorder { from, to -> moves.add(from to to) }
        assertEquals(listOf("Move down"), labels(0))
        assertEquals(listOf("Move up", "Move down"), labels(1))
        assertEquals(listOf("Move up"), labels(2))
        run(1, "Move up")
        run(1, "Move down")
        assertEquals(listOf(1 to 0, 1 to 2), moves)
    }

    @Test fun `a fixed row keeps its place`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        list.enableDragToReorder(canDrag = { it != 1 }) { from, to -> moves.add(from to to) }
        assertEquals(listOf("Move down"), labels(0))
        assertEquals(emptyList<String>(), labels(1))
        run(2, "Move up")
        assertEquals(listOf(2 to 0), moves)
        fun holder(position: Int) = checkNotNull(list.recyclerView.findViewHolderForAdapterPosition(position))
        val drag = checkNotNull(list.dragCallback)
        assertEquals(false, drag.canDropOver(list.recyclerView, holder(0), holder(1)))
        assertEquals(true, drag.canDropOver(list.recyclerView, holder(0), holder(2)))
    }

    @Test fun `side by side rows move back and forward`() {
        list.enableDragToReorder { _, _ -> true }
        list.spanCount = 2
        repeat(3) { idle() }
        assertEquals(listOf("Move back", "Move forward"), labels(1))
    }
}
