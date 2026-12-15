package io.github.vivekkumar9798.superlist.view.animation

import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView

internal class RowItemAnimator(private val entrance: RowEntranceAnimator) : DefaultItemAnimator() {

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean {
        if (!entrance.isEntering(holder.itemView)) return super.animateAdd(holder)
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
