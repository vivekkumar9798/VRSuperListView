package io.github.vivekkumar9798.superlist.view.expansion

import android.view.View
import android.widget.TextView
import io.github.vivekkumar9798.superlist.expansion.ExpansionState
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.view.RowBinding
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.inflateRow
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExpandableAdapterTest {
    private data class Section(val id: Int, val items: List<String>)

    private val activity = newActivity()
    private val expansion = ExpansionState()
    private val childClicks = mutableListOf<String>()
    private val adapter = ExpandableAdapter<Section, String, RowBinding, RowBinding>(
        expansion = expansion,
        groupId = { it.id },
        childrenOf = { it.items },
        childId = { it },
        inflateGroup = { inflater, parent -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
        inflateChild = { inflater, parent -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
        bindGroup = { row, section, expanded -> (row.root as TextView).text = "${section.id}:$expanded" },
        bindChild = { row, _, child -> (row.root as TextView).text = child },
        onChildClick = { _, child -> childClicks += child },
    )
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }

    private fun show(vararg sections: Section) {
        adapter.submitGroups(sections.toList())
        list.controller.showItems(isEmpty = sections.isEmpty())
        settle()
    }

    private fun settle() = repeat(60) {
        idle()
        Thread.sleep(5)
    }

    private fun texts() = (0 until adapter.itemCount).map { (list.recyclerView.rowAt(it) as TextView).text.toString() }

    private val two = arrayOf(Section(1, listOf("a", "b")), Section(2, listOf("a", "c")))

    @Test fun `starts closed`() {
        show(*two)
        assertEquals(listOf("1:false", "2:false"), texts())
    }

    @Test fun `tapping a group opens and closes it in place`() {
        show(*two)
        val header = list.recyclerView.rowAt(0)
        header.performClick()
        settle()
        assertEquals(listOf("1:true", "a", "b", "2:false"), texts())
        assertSame(header, list.recyclerView.rowAt(0))
        header.performClick()
        settle()
        assertEquals(listOf("1:false", "2:false"), texts())
    }

    @Test fun `rapid taps end in the right state`() {
        show(*two)
        repeat(7) { list.recyclerView.rowAt(0).performClick() }
        settle()
        assertEquals(listOf("1:true", "a", "b", "2:false"), texts())
    }

    @Test fun `state changes from outside are shown`() {
        show(*two)
        expansion.expandAll(listOf(1, 2))
        settle()
        assertEquals(listOf("1:true", "a", "b", "2:true", "a", "c"), texts())
    }

    @Test fun `child click reports the child and item listener does not break toggling`() {
        list.setOnItemClickListener { }
        show(*two)
        list.recyclerView.rowAt(1).performClick()
        settle()
        list.recyclerView.rowAt(3).performClick()
        assertEquals(listOf("c"), childClicks)
    }

    @Test fun `new data keeps groups open`() {
        expansion.expand(2)
        show(*two)
        show(Section(9, emptyList()), Section(2, listOf("a", "c", "d")))
        assertEquals(listOf("9:false", "2:true", "a", "c", "d"), texts())
        assertEquals(2, adapter.groupAt(2).id)
        assertEquals("a", adapter.childAt(2))
        assertNull(adapter.childAt(1))
    }

    @Test fun `groups fill the width of a grid`() {
        list.spanCount = 2
        expansion.expand(1)
        show(*two)
        fun row(position: Int): View = list.recyclerView.rowAt(position)
        assertEquals(list.recyclerView.width, row(0).width)
        assertEquals(list.recyclerView.width / 2, row(1).width)
        assertEquals(row(1).top, row(2).top)
    }

    @Test fun `a screen that is gone is no longer updated`() {
        show(*two)
        activity.setContentView(View(activity))
        expansion.expand(1)
        settle()
        assertEquals(2, adapter.itemCount)
        activity.setContentView(list)
        settle()
        assertEquals(listOf("1:true", "a", "b", "2:false"), texts())
    }

    @Test fun `no groups is empty`() {
        show(*two)
        adapter.submitGroups(emptyList())
        settle()
        assertEquals(ContentState.Empty, list.controller.state.value.content)
    }
}
