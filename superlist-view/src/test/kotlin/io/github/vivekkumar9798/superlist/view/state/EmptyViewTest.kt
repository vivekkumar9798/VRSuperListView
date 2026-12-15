package io.github.vivekkumar9798.superlist.view.state

import android.graphics.Color
import android.view.View
import android.widget.TextView
import io.github.vivekkumar9798.superlist.view.R
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EmptyViewTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }

    private fun showEmpty() {
        list.controller.showItems(isEmpty = true)
        idle()
    }

    private fun text(id: Int) = list.findViewById<TextView>(id)

    @Test fun `only the title shows by default`() {
        showEmpty()
        assertTrue(text(R.id.vrsl_empty_title).isShown)
        assertFalse(list.findViewById<View>(R.id.vrsl_empty_icon).isShown)
        assertFalse(text(R.id.vrsl_empty_message).isShown)
        assertFalse(text(R.id.vrsl_empty_button).isShown)
    }

    @Test fun `content can be set before and after it is shown`() {
        var clicks = 0
        list.setEmptyTitle("No bookings")
        list.setEmptyTextColor(Color.MAGENTA)
        showEmpty()
        list.setEmptyMessage("Book a service to see it here")
        list.setEmptyIcon(android.R.drawable.ic_menu_search)
        list.setEmptyButton("Book now") { clicks++ }
        assertEquals("No bookings", text(R.id.vrsl_empty_title).text.toString())
        assertEquals(Color.MAGENTA, text(R.id.vrsl_empty_title).currentTextColor)
        assertEquals(Color.MAGENTA, text(R.id.vrsl_empty_message).currentTextColor)
        assertTrue(text(R.id.vrsl_empty_message).isShown)
        assertTrue(list.findViewById<View>(R.id.vrsl_empty_icon).isShown)
        text(R.id.vrsl_empty_button).performClick()
        assertEquals(1, clicks)
    }

    @Test fun `empty view can be hidden and shown`() {
        showEmpty()
        list.hideEmptyView()
        assertFalse(text(R.id.vrsl_empty_title).isShown)
        list.showEmptyView()
        assertTrue(text(R.id.vrsl_empty_title).isShown)
    }

    @Test fun `showEmptyView does not cover rows`() {
        adapter.submitAndWait(rows(1..3))
        list.controller.showItems(isEmpty = false)
        list.showEmptyView()
        idle()
        assertTrue(list.recyclerView.isShown)
        assertNull(text(R.id.vrsl_empty_title))
    }

    @Test fun `own view replaces the built in one and can be removed`() {
        showEmpty()
        val own = TextView(activity).apply { text = "Mine" }
        list.setEmptyView(own)
        assertTrue(own.isShown)
        assertNull(text(R.id.vrsl_empty_title))
        adapter.submitAndWait(rows(1..3))
        idle()
        assertFalse(own.isShown)
        adapter.submitAndWait(emptyList())
        list.setEmptyView(null)
        idle()
        assertNull(own.parent)
        assertTrue(text(R.id.vrsl_empty_title).isShown)
    }
}
