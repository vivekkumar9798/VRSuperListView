package io.github.vivekkumar9798.superlist.view

import android.os.Parcelable
import android.util.SparseArray
import android.view.View
import android.widget.LinearLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VRSuperListViewTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
        idle()
    }

    private fun showRows(range: IntRange) {
        adapter.submitAndWait(rows(range))
        list.controller.showItems(isEmpty = range.isEmpty())
        idle()
    }

    private fun text(id: Int) = activity.getString(id)
    private fun shown(text: String): Boolean {
        val found = ArrayList<View>()
        list.findViewsWithText(found, text, View.FIND_VIEWS_WITH_TEXT)
        return found.any { it.isShown }
    }

    private fun visibleStates() = buildSet {
        if (list.recyclerView.isShown) add("content")
        if (shown(text(R.string.vrsl_empty))) add("empty")
        if (shown(text(R.string.vrsl_error))) add("error")
    }

    @Test fun `shows one state at a time`() {
        assertEquals(emptySet<String>(), visibleStates())
        list.controller.showItems(isEmpty = false); idle()
        assertEquals(setOf("content"), visibleStates())
        list.controller.showItems(isEmpty = true); idle()
        assertEquals(setOf("empty"), visibleStates())
        list.controller.showError(); idle()
        assertEquals(setOf("error"), visibleStates())
        list.controller.showLoading(); idle()
        assertEquals(emptySet<String>(), visibleStates())
    }

    @Test fun `custom empty layout is used`() {
        val attrs = Robolectric.buildAttributeSet()
            .addAttribute(R.attr.vrsl_emptyLayout, "@android:layout/simple_list_item_2").build()
        val custom = VRSuperListView(activity, attrs)
        activity.setContentView(custom)
        custom.controller.showItems(isEmpty = true); idle()
        assertTrue(custom.findViewById<View>(android.R.id.text2).isShown)
    }

    @Test fun `clearing the adapter shows empty`() {
        showRows(1..3)
        adapter.submitAndWait(emptyList())
        assertEquals(ContentState.Empty, list.controller.state.value.content)
    }

    @Test fun `spanCount builds a grid`() {
        list.spanCount = 2
        assertEquals(2, (list.recyclerView.layoutManager as GridLayoutManager).spanCount)
        list.spanCount = 1
        assertFalse(list.recyclerView.layoutManager is GridLayoutManager)
    }

    @Test fun `changing spanCount keeps the position`() {
        showRows(1..100)
        list.recyclerView.jumpTo(60)
        val first = (list.recyclerView.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition()
        list.spanCount = 2
        idle()
        val after = (list.recyclerView.layoutManager as LinearLayoutManager)
        assertTrue(first in after.findFirstVisibleItemPosition()..after.findLastVisibleItemPosition())
    }

    @Test fun `refresh is off without a listener`() {
        assertFalse(list.swipeRefreshLayout.isEnabled)
        list.setOnRefreshListener { }
        assertTrue(list.swipeRefreshLayout.isEnabled)
        list.setOnRefreshListener(null)
        assertFalse(list.swipeRefreshLayout.isEnabled)
    }

    @Test fun `failed refresh keeps rows`() {
        showRows(1..3)
        list.controller.beginRefresh(); idle()
        assertTrue(list.swipeRefreshLayout.isRefreshing)
        assertEquals(setOf("content"), visibleStates())
        list.controller.showError(); idle()
        assertFalse(list.swipeRefreshLayout.isRefreshing)
        assertEquals(setOf("content"), visibleStates())
    }

    @Test fun `retry shows loading and calls back`() {
        var calls = 0
        list.setOnRetryListener { calls++ }
        list.controller.showError(); idle()
        list.findViewById<View>(R.id.vrsl_retry).performClick()
        assertEquals(1, calls)
        assertEquals(ContentState.Loading, list.controller.state.value.content)
    }

    @Test fun `retry button is hidden without a listener`() {
        list.controller.showError(); idle()
        assertFalse(list.findViewById<View>(R.id.vrsl_retry).isShown)
    }

    @Test fun `item click reports position`() {
        var clicked = -1
        showRows(1..5)
        list.setOnItemClickListener { clicked = it }
        list.recyclerView.rowAt(2).performClick()
        assertEquals(2, clicked)
    }

    @Test fun `row gap follows the divider height`() {
        val attrs = Robolectric.buildAttributeSet().addAttribute(R.attr.vrsl_dividerHeight, "7px").build()
        val custom = VRSuperListView(activity, attrs)
        val rows = rowAdapter()
        custom.setAdapter(rows)
        activity.setContentView(custom)
        rows.submitAndWait(rows(1..3))
        custom.controller.showItems(isEmpty = false); idle()
        assertEquals(custom.recyclerView.rowAt(0).bottom + 7, custom.recyclerView.rowAt(1).top)
    }

    private fun gapWith(vararg attributes: Pair<Int, String>): Int {
        val attrs = Robolectric.buildAttributeSet()
            .apply { attributes.forEach { (name, value) -> addAttribute(name, value) } }.build()
        val custom = VRSuperListView(activity, attrs)
        val rows = rowAdapter()
        custom.setAdapter(rows)
        activity.setContentView(custom)
        rows.submitAndWait(rows(1..3))
        custom.controller.showItems(isEmpty = false); idle()
        return custom.recyclerView.rowAt(1).top - custom.recyclerView.rowAt(0).bottom
    }

    @Test fun `row gap follows the vertical spacing`() = assertEquals(8, gapWith(R.attr.vrsl_verticalSpacing to "8px"))

    @Test fun `row gap works when stacked from the end`() =
        assertEquals(8, gapWith(R.attr.vrsl_verticalSpacing to "8px", R.attr.vrsl_stackFromEnd to "true"))

    @Test fun `row gap survives a prepend`() {
        val attrs = Robolectric.buildAttributeSet()
            .addAttribute(R.attr.vrsl_verticalSpacing, "8px")
            .addAttribute(R.attr.vrsl_stackFromEnd, "true").build()
        val custom = VRSuperListView(activity, attrs)
        val rows = rowAdapter()
        custom.setAdapter(rows)
        activity.setContentView(custom)
        rows.submitAndWait(rows(21..40))
        custom.controller.showItems(isEmpty = false); idle()
        rows.submitAndWait(rows(1..40)); idle()
        val last = (custom.recyclerView.layoutManager as LinearLayoutManager).findLastVisibleItemPosition()
        assertEquals(8, custom.recyclerView.rowAt(last).top - custom.recyclerView.rowAt(last - 1).bottom)
    }

    @Test fun `two lists restore separately`() {
        fun build(load: Boolean): Pair<LinearLayout, List<VRSuperListView>> {
            val parent = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            val lists = listOf(101, 102).map { viewId ->
                VRSuperListView(activity).apply {
                    id = viewId
                    val rows = rowAdapter()
                    setAdapter(rows)
                    tag = rows
                    parent.addView(this, LinearLayout.LayoutParams(-1, 0, 1f))
                }
            }
            if (load) activity.setContentView(parent)
            return parent to lists
        }
        @Suppress("UNCHECKED_CAST")
        fun load(view: VRSuperListView) {
            (view.tag as BindingListAdapter<Row, RowBinding>).submitAndWait(rows(1..100))
            view.controller.showItems(isEmpty = false); idle()
        }
        fun first(view: VRSuperListView) =
            (view.recyclerView.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition()

        val (parent, lists) = build(load = true)
        lists.forEach(::load)
        lists.zip(listOf(10, 40)).forEach { (view, position) ->
            (view.recyclerView.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(position, 0)
        }
        idle()
        val saved = SparseArray<Parcelable>()
        parent.saveHierarchyState(saved)

        val (newParent, newLists) = build(load = false)
        newParent.restoreHierarchyState(saved)
        activity.setContentView(newParent); idle()
        newLists.forEach(::load)
        assertEquals(listOf(10, 40), newLists.map(::first))
    }
}
