package io.github.vivekkumar9798.superlist.view.swipe

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

internal class SwipeToDismissCallback(
    private val dataCount: () -> Int,
    private val isHorizontal: () -> Boolean,
    private val canStart: () -> Boolean,
    private val canDismiss: (Int) -> Boolean,
    private val onDismiss: (Int) -> Boolean,
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.START or ItemTouchHelper.END) {

    override fun getSwipeDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        val position = viewHolder.absoluteAdapterPosition
        val allowed = canStart() && position in 0 until dataCount() && canDismiss(position)
        return when {
            !allowed -> 0
            isHorizontal() -> ItemTouchHelper.UP or ItemTouchHelper.DOWN
            else -> super.getSwipeDirs(recyclerView, viewHolder)
        }
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ): Boolean = false

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val position = viewHolder.absoluteAdapterPosition
        if (position !in 0 until dataCount()) return
        val adapter = viewHolder.bindingAdapter
        val localPosition = viewHolder.bindingAdapterPosition
        if (!onDismiss(position)) adapter?.notifyItemChanged(localPosition)
    }
}
