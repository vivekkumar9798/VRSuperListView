package io.github.vivekkumar9798.superlist.view

import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.ItemAnimation

internal class RowAnimator(private val entrance: RowEntrance) : DefaultItemAnimator() {

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean {
        if (entrance.animation == ItemAnimation.NONE) return super.animateAdd(holder)
        dispatchAddFinished(holder)
        return false
    }

    override fun animateRemove(holder: RecyclerView.ViewHolder): Boolean {
        entrance.finish(holder.itemView)
        return super.animateRemove(holder)
    }

    override fun animateMove(holder: RecyclerView.ViewHolder, fromX: Int, fromY: Int, toX: Int, toY: Int): Boolean {
        entrance.finish(holder.itemView)
        return super.animateMove(holder, fromX, fromY, toX, toY)
    }

    override fun animateChange(
        oldHolder: RecyclerView.ViewHolder,
        newHolder: RecyclerView.ViewHolder?,
        fromX: Int,
        fromY: Int,
        toX: Int,
        toY: Int,
    ): Boolean {
        entrance.finish(oldHolder.itemView)
        newHolder?.let { entrance.finish(it.itemView) }
        return super.animateChange(oldHolder, newHolder, fromX, fromY, toX, toY)
    }
}
