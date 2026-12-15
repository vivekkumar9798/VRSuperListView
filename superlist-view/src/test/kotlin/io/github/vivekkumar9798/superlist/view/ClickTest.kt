package io.github.vivekkumar9798.superlist.view

import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ClickTest {
    private val activity = newActivity()

    private fun VRSuperListView.show(adapter: BindingListAdapter<Row, RowBinding>, count: Int) {
        activity.setContentView(this)
        setAdapter(adapter)
        adapter.submitAndWait(rows(1..count))
        controller.showItems(isEmpty = false)
        repeat(5) { idle() }
    }

    @Test fun `rows are not clickable after the listener is removed`() {
        val list = VRSuperListView(activity)
        list.show(rowAdapter(), 3)
        list.setOnItemClickListener { }
        assertEquals(true, list.recyclerView.rowAt(0).isClickable)
        list.setOnItemClickListener(null)
        assertEquals(false, list.recyclerView.rowAt(0).isClickable)
    }

    @Test fun `a click set by the adapter is kept`() {
        var clicks = 0
        val list = VRSuperListView(activity)
        val adapter = BindingListAdapter<Row, RowBinding>(
            idOf = { it.id },
            inflate = { inflater, parent, _ -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
            bind = { row, _ -> row.root.setOnClickListener { clicks++ } },
        )
        list.show(adapter, 2)
        list.setOnItemClickListener(null)
        list.recyclerView.rowAt(0).performClick()
        assertEquals(1, clicks)
    }

    @Test fun `tapping a page loader without a retry button retries`() {
        val attrs = Robolectric.buildAttributeSet()
            .addAttribute(R.attr.vrsl_loadMoreLayout, "@android:layout/simple_list_item_1")
            .build()
        val list = VRSuperListView(activity, attrs)
        var loads = 0
        list.setOnItemClickListener { }
        list.setOnLoadMoreListener(Edge.BOTTOM) { loads++ }
        list.show(rowAdapter(), 20)
        assertEquals(1, loads)
        list.controller.loadMoreFailed(Edge.BOTTOM)
        repeat(5) { idle() }
        list.recyclerView.jumpTo(20)
        list.recyclerView.rowAt(20).performClick()
        assertEquals(2, loads)
    }
}
