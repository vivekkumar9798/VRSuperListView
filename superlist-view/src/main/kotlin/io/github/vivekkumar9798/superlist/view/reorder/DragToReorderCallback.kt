package io.github.vivekkumar9798.superlist.view.reorder

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

internal class DragToReorderCallback(
    private val dataCount: () -> Int,
    private val directions: () -> Int,
    private val canStart: () -> Boolean,
    val canDrag: (Int) -> Boolean,
    val moveRow: (from: Int, to: Int) -> Boolean,
) : ItemTouchHelper.Callback() {

    private var waitsForData = false

    fun onDataChanged() {
        waitsForData = false
    }

    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        val position = viewHolder.absoluteAdapterPosition
        val allowed = canStart() && position in 0 until dataCount() && canDrag(position)
        return if (allowed) makeMovementFlags(directions(), 0) else 0
    }

    override fun canDropOver(
        recyclerView: RecyclerView,
        current: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ): Boolean {
        val position = target.absoluteAdapterPosition
        return position in 0 until dataCount() && canDrag(position)
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ): Boolean {
        val from = viewHolder.absoluteAdapterPosition
        val to = target.absoluteAdapterPosition
        val rows = 0 until dataCount()
        if (waitsForData || from !in rows || to !in rows) return false
        waitsForData = true
        val moved = moveRow(from, to)
        if (!moved) waitsForData = false
        return moved
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        waitsForData = false
    }

    override fun isItemViewSwipeEnabled(): Boolean = false

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit
}
