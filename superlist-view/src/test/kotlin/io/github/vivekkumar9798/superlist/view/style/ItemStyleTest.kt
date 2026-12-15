package io.github.vivekkumar9798.superlist.view.style

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.view.R
import io.github.vivekkumar9798.superlist.view.Row
import io.github.vivekkumar9798.superlist.view.RowBinding
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.inflateRow
import io.github.vivekkumar9798.superlist.view.jumpTo
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rowAt
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ItemStyleTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val density = activity.resources.displayMetrics.density
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }

    private fun show(count: Int = 5) {
        adapter.submitAndWait(rows(1..count))
        list.controller.showItems(isEmpty = false)
        idle()
    }

    private fun text(position: Int) = list.recyclerView.rowAt(position) as TextView

    @Test fun `card look is applied to every row`() {
        list.setItemBackgroundColor(Color.YELLOW)
        list.setItemCornerRadius(12f)
        list.setItemElevation(4f)
        list.setItemStroke(Color.RED, 2f)
        show()
        for (position in 0..4) {
            val row = list.recyclerView.rowAt(position)
            val background = row.background as GradientDrawable
            assertEquals(Color.YELLOW, background.color!!.defaultColor)
            assertEquals(12f * density, background.cornerRadius, 0.01f)
            assertEquals(4f * density, row.elevation, 0.01f)
            assertTrue(row.clipToOutline)
            row.draw(Canvas(Bitmap.createBitmap(row.width, row.height, Bitmap.Config.ARGB_8888)))
            val outline = Outline().also(background::getOutline)
            assertFalse(outline.isEmpty)
        }
    }

    @Test fun `text look is applied and keeps bold`() {
        val bold = BindingListAdapter<Row, RowBinding>(
            idOf = { it.id },
            inflate = { inflater, parent, _ -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
            bind = { binding, row -> (binding.root as TextView).setTypeface(Typeface.DEFAULT, row.id % 2) },
        )
        list.setAdapter(bold)
        bold.submitAndWait(rows(1..4))
        list.controller.showItems(isEmpty = false)
        list.setItemTextColor(Color.BLUE)
        list.setItemFont(Typeface.SERIF)
        list.setItemTextSize(21f)
        idle()
        assertEquals(Color.BLUE, text(1).currentTextColor)
        assertEquals(21f * activity.resources.displayMetrics.scaledDensity, text(1).textSize, 0.01f)
        assertEquals(Typeface.create(Typeface.SERIF, Typeface.BOLD), text(0).typeface)
        assertEquals(Typeface.create(Typeface.SERIF, Typeface.NORMAL), text(1).typeface)
    }

    @Test fun `text look can target chosen views only`() {
        list.setItemTextColor(Color.BLUE, View.generateViewId())
        show()
        assertFalse(text(0).currentTextColor == Color.BLUE)
        list.setItemTextColor(Color.BLUE, android.R.id.text1)
        idle()
        assertEquals(Color.BLUE, text(0).currentTextColor)
    }

    @Test fun `later targeted color wins over the general one`() {
        list.setItemTextColor(Color.BLUE)
        list.setItemTextColor(Color.GREEN, android.R.id.text1)
        show()
        assertEquals(Color.GREEN, text(0).currentTextColor)
    }

    @Test fun `changing the look keeps the scroll position`() {
        show(100)
        list.recyclerView.jumpTo(60)
        val before = list.recyclerView.getChildAdapterPosition(list.recyclerView.getChildAt(0))
        list.setItemBackgroundColor(Color.CYAN)
        idle()
        val first = list.recyclerView.getChildAt(0)
        assertEquals(before, list.recyclerView.getChildAdapterPosition(first))
        assertEquals(Color.CYAN, (first.background as GradientDrawable).color!!.defaultColor)
    }

    @Test fun `clearing the look gives rows their own look back`() {
        show()
        val own = text(0).currentTextColor
        list.setItemBackgroundColor(Color.CYAN)
        list.setItemTextColor(Color.BLUE)
        list.setItemElevation(5f)
        idle()
        list.clearItemStyle()
        idle()
        assertNull(list.recyclerView.rowAt(0).background)
        assertEquals(0f, list.recyclerView.rowAt(0).elevation, 0f)
        assertEquals(own, text(0).currentTextColor)
    }

    @Test fun `background tint of the row does not change the chosen color`() {
        val tinted = BindingListAdapter<Row, RowBinding>(
            idOf = { it.id },
            inflate = { inflater, parent, _ ->
                inflateRow(inflater, parent, android.R.layout.simple_list_item_1).also {
                    it.root.backgroundTintList = ColorStateList.valueOf(Color.GRAY)
                }
            },
            bind = { _, _ -> },
        )
        list.setAdapter(tinted)
        list.setItemBackgroundColor(Color.YELLOW)
        tinted.submitAndWait(rows(1..3))
        list.controller.showItems(isEmpty = false)
        idle()
        assertNull(list.recyclerView.rowAt(0).backgroundTintList)
    }

    @Test fun `scroll bar can be hidden and shown`() {
        assertTrue(list.recyclerView.isVerticalScrollBarEnabled)
        list.hideScrollBar()
        assertFalse(list.recyclerView.isVerticalScrollBarEnabled)
        list.showScrollBar()
        assertTrue(list.recyclerView.isVerticalScrollBarEnabled)
    }

    @Test fun `shadow fades in with the row`() {
        list.setItemElevation(6f)
        list.itemAnimation = ItemAnimation.FADE
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        show()
        val row = list.recyclerView.rowAt(4)
        assertTrue(row.alpha < 1f)
        assertEquals(row.elevation * row.alpha, row.z, 0.01f)
        repeat(60) { idle() }
        assertEquals(row.elevation, row.z, 0f)
    }

    @Test fun `page loader is not styled`() {
        list.setItemBackgroundColor(Color.CYAN)
        list.setOnLoadMoreListener(Edge.BOTTOM) { }
        show()
        val loader = list.recyclerView.rowAt(5)
        assertNotNull(loader.findViewById<View>(R.id.vrsl_progress))
        assertNull(loader.background)
    }
}
