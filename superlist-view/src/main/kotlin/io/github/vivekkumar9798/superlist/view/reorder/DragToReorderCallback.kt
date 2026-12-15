package io.github.vivekkumar9798.superlist.view.reorder

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

internal class DragToReorderCallback(
    private val dataCount: () -> Int,
    private val directions: () -> Int,
    private val canDrag: (Int) -> Boolean,
    private val onMove: (from: Int, to: Int) -> Boolean,
) : ItemTouchHelper.Callback() {

    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        val position = viewHolder.absoluteAdapterPosition
        val allowed = position in 0 until dataCount() && canDrag(position)
        return if (allowed) makeMovementFlags(directions(), 0) else 0
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ): Boolean {
        val from = viewHolder.absoluteAdapterPosition
        val to = target.absoluteAdapterPosition
        val rows = 0 until dataCount()
        return from in rows && to in rows && onMove(from, to)
    }

    override fun isItemViewSwipeEnabled(): Boolean = false

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit
}
