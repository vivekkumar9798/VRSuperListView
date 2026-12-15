package io.github.vivekkumar9798.superlist.view.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

public class BindingListAdapter<T : Any, B : ViewBinding>(
    idOf: (T) -> Any,
    private val inflate: (inflater: LayoutInflater, parent: ViewGroup, viewType: Int) -> B,
    private val typeOf: (T) -> Int = { 0 },
    private val bind: (binding: B, item: T) -> Unit,
) : ListAdapter<T, BindingListAdapter.Holder<B>>(ItemDiff(idOf)) {

    override fun getItemViewType(position: Int): Int = typeOf(getItem(position))

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder<B> =
        Holder(inflate(LayoutInflater.from(parent.context), parent, viewType))

    override fun onBindViewHolder(holder: Holder<B>, position: Int) {
        bind(holder.binding, getItem(position))
    }

    public class Holder<B : ViewBinding>(public val binding: B) : RecyclerView.ViewHolder(binding.root)

    private class ItemDiff<T : Any>(private val idOf: (T) -> Any) : DiffUtil.ItemCallback<T>() {
        override fun areItemsTheSame(oldItem: T, newItem: T): Boolean = idOf(oldItem) == idOf(newItem)

        @SuppressLint("DiffUtilEquals")
        override fun areContentsTheSame(oldItem: T, newItem: T): Boolean = oldItem == newItem
    }
}
