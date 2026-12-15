package io.github.vivekkumar9798.superlist.view

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

public class SimpleListAdapter<T : Any>(
    idOf: (T) -> Any,
    private val layoutFor: (T) -> Int,
    private val bind: (view: View, item: T) -> Unit,
) : ListAdapter<T, RecyclerView.ViewHolder>(ItemDiff(idOf)) {

    override fun getItemViewType(position: Int): Int = layoutFor(getItem(position))

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        Holder(LayoutInflater.from(parent.context).inflate(viewType, parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        bind(holder.itemView, getItem(position))
    }

    private class Holder(view: View) : RecyclerView.ViewHolder(view)

    private class ItemDiff<T : Any>(private val idOf: (T) -> Any) : DiffUtil.ItemCallback<T>() {
        override fun areItemsTheSame(oldItem: T, newItem: T): Boolean = idOf(oldItem) == idOf(newItem)

        @SuppressLint("DiffUtilEquals")
        override fun areContentsTheSame(oldItem: T, newItem: T): Boolean = oldItem == newItem
    }
}
