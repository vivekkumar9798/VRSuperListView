package io.github.vivekkumar9798.superlist.view.decoration

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import io.github.vivekkumar9798.superlist.style.DividerVisibility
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
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DividerTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private val density = activity.resources.displayMetrics.density
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
    }

    private val gap get() = list.recyclerView.rowAt(1).top - list.recyclerView.rowAt(0).bottom

    private fun lineColor(): Int {
        val bitmap = Bitmap.createBitmap(list.width, list.height, Bitmap.Config.ARGB_8888)
        list.recyclerView.draw(Canvas(bitmap))
        return bitmap.getPixel(list.width / 2, list.recyclerView.rowAt(0).bottom + 1)
    }

    @Before fun setUp() {
        adapter.submitAndWait(rows(1..4))
        list.controller.showItems(isEmpty = false)
        list.setDivider(Color.RED, heightDp = 4f)
        idle()
    }

    @Test fun `shown divider takes space and is drawn`() {
        assertEquals((4 * density).toInt(), gap)
        assertEquals(Color.RED, lineColor())
    }

    @Test fun `hidden divider keeps its space`() {
        list.hideDivider()
        idle()
        assertEquals(DividerVisibility.INVISIBLE, list.dividerVisibility)
        assertEquals((4 * density).toInt(), gap)
        assertEquals(Color.TRANSPARENT, lineColor())
    }

    @Test fun `gone divider gives its space back and can return`() {
        list.goneDivider()
        idle()
        assertEquals(0, gap)
        list.showDivider()
        idle()
        assertEquals((4 * density).toInt(), gap)
        assertEquals(Color.RED, lineColor())
    }

    @Test fun `spacing stays when the divider is gone`() {
        list.setItemSpacing(horizontalDp = 0f, verticalDp = 10f)
        list.goneDivider()
        idle()
        assertEquals((10 * density).toInt(), gap)
    }
}
