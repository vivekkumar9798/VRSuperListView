package io.github.vivekkumar9798.superlist.view.decoration

import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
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

    val hasRowGap: Boolean get() = lineSpace + vertical + horizontal > 0

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        outRect.setEmpty()
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        when (val manager = parent.layoutManager) {
            is GridLayoutManager -> setGridOffsets(outRect, view, position, parent, manager)
            is StaggeredGridLayoutManager -> setStaggeredOffsets(outRect, view, parent, manager)
            is LinearLayoutManager -> if (position < parent.lastPosition) {
                setRowGap(outRect, parent, manager.orientation == RecyclerView.HORIZONTAL)
            }
        }
    }

    private fun setGridOffsets(
        outRect: Rect,
        view: View,
        position: Int,
        parent: RecyclerView,
        grid: GridLayoutManager,
    ) {
        val spans = grid.spanCount
        val lookup = grid.spanSizeLookup
        val sideways = grid.orientation == RecyclerView.HORIZONTAL
        val params = view.layoutParams as GridLayoutManager.LayoutParams
        var used = params.spanIndex + params.spanSize
        var next = position + 1
        while (used <= spans && next <= parent.lastPosition) used += lookup.getSpanSize(next++)
        if (used > spans) setRowGap(outRect, parent, sideways)
        if (params.spanSize < spans) {
            setColumnGap(outRect, parent, sideways, params.spanIndex, params.spanSize, spans)
        }
    }

    private fun setStaggeredOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        grid: StaggeredGridLayoutManager,
    ) {
        val sideways = grid.orientation == RecyclerView.HORIZONTAL
        setRowGap(outRect, parent, sideways)
        val params = view.layoutParams as StaggeredGridLayoutManager.LayoutParams
        if (!params.isFullSpan) setColumnGap(outRect, parent, sideways, params.spanIndex, 1, grid.spanCount)
    }

    private fun setRowGap(outRect: Rect, parent: RecyclerView, sideways: Boolean) {
        when {
            !sideways -> outRect.bottom = lineSpace + vertical
            parent.isRtl -> outRect.left = horizontal
            else -> outRect.right = horizontal
        }
    }

    private fun setColumnGap(
        outRect: Rect,
        parent: RecyclerView,
        sideways: Boolean,
        index: Int,
        size: Int,
        spans: Int,
    ) {
        val gap = if (sideways) vertical else horizontal
        val before = gap * index / spans
        val after = gap - gap * (index + size) / spans
        if (sideways) {
            outRect.top = before
            outRect.bottom = after
        } else {
            outRect.left = if (parent.isRtl) after else before
            outRect.right = if (parent.isRtl) before else after
        }
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val line = divider ?: return
        if (visibility != DividerVisibility.VISIBLE || dividerHeight == 0) return
        val manager = parent.layoutManager
        val isList = manager is LinearLayoutManager && manager !is GridLayoutManager
        if (!isList || (manager as LinearLayoutManager).orientation == RecyclerView.HORIZONTAL) return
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

    private val RecyclerView.isRtl: Boolean get() = layoutDirection == View.LAYOUT_DIRECTION_RTL

    private val RecyclerView.lastPosition: Int get() = (adapter?.itemCount ?: 0) - 1

    private companion object {
        const val OPAQUE = 255
    }
}
