package io.github.vivekkumar9798.superlist.view.decoration

import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.style.DividerVisibility
import kotlin.math.roundToInt

internal class RowSpacingDecoration(
    var divider: Drawable?,
    var dividerHeight: Int,
    var horizontal: Int,
    var vertical: Int,
    var visibility: DividerVisibility,
) : RecyclerView.ItemDecoration() {

    private val lineSpace: Int get() = if (visibility == DividerVisibility.GONE) 0 else dividerHeight

    val hasRowGap: Boolean get() = lineSpace + vertical > 0

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        outRect.setEmpty()
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val grid = parent.layoutManager as? GridLayoutManager
        val lastPosition = parent.lastPosition
        if (grid == null) {
            if (position < lastPosition) outRect.bottom = lineSpace + vertical
            return
        }
        val spans = grid.spanCount
        val lookup = grid.spanSizeLookup
        if (lookup.getSpanGroupIndex(position, spans) < lookup.getSpanGroupIndex(lastPosition, spans)) {
            outRect.bottom = lineSpace + vertical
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
        val line = divider ?: return
        if (visibility != DividerVisibility.VISIBLE || dividerHeight == 0) return
        if (parent.layoutManager is GridLayoutManager) return
        val left = parent.paddingLeft
        val right = parent.width - parent.paddingRight
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || position >= parent.lastPosition) continue
            val top = child.bottom + child.translationY.roundToInt() + vertical / 2
            line.setBounds(left, top, right, top + dividerHeight)
            line.alpha = (child.alpha * OPAQUE).roundToInt()
            line.draw(canvas)
        }
    }

    private val RecyclerView.lastPosition: Int get() = (adapter?.itemCount ?: 0) - 1

    private companion object {
        const val OPAQUE = 255
    }
}
