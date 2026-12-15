package io.github.vivekkumar9798.superlist.view.decoration

import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToInt

internal class RowSpacingDecoration(
    private val divider: Drawable?,
    private val dividerHeight: Int,
    private val horizontal: Int,
    private val vertical: Int,
) : RecyclerView.ItemDecoration() {

    val hasRowGap: Boolean = dividerHeight + vertical > 0

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        outRect.setEmpty()
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val grid = parent.layoutManager as? GridLayoutManager
        val lastPosition = parent.lastPosition
        if (grid == null) {
            if (position < lastPosition) outRect.bottom = dividerHeight + vertical
            return
        }
        val spans = grid.spanCount
        val lookup = grid.spanSizeLookup
        if (lookup.getSpanGroupIndex(position, spans) < lookup.getSpanGroupIndex(lastPosition, spans)) {
            outRect.bottom = dividerHeight + vertical
        }
        val params = view.layoutParams as GridLayoutManager.LayoutParams
        if (params.spanSize == spans) return
        val before = horizontal * params.spanIndex / spans
        val after = horizontal - horizontal * (params.spanIndex + params.spanSize) / spans
        val rtl = parent.layoutDirection == View.LAYOUT_DIRECTION_RTL
        outRect.left = if (rtl) after else before
        outRect.right = if (rtl) before else after
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        if (divider == null || dividerHeight == 0 || parent.layoutManager is GridLayoutManager) return
        val left = parent.paddingLeft
        val right = parent.width - parent.paddingRight
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || position >= parent.lastPosition) continue
            val top = child.bottom + child.translationY.roundToInt() + vertical / 2
            divider.setBounds(left, top, right, top + dividerHeight)
            divider.draw(canvas)
        }
    }

    private val RecyclerView.lastPosition: Int get() = (adapter?.itemCount ?: 0) - 1
}
