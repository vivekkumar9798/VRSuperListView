package io.github.vivekkumar9798.superlist.view.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.view.R

internal class LoadMoreFooterAdapter(
    private val layout: () -> Int,
    private val onRetry: () -> Unit,
) : RecyclerView.Adapter<LoadMoreFooterAdapter.Holder>() {

    var state: LoadMoreState = LoadMoreState.Idle
        set(value) {
            val wasShown = field.hasIndicator
            val changed = field != value
            field = value
            when {
                !wasShown && value.hasIndicator -> notifyItemInserted(0)
                wasShown && !value.hasIndicator -> notifyItemRemoved(0)
                wasShown && changed -> notifyItemChanged(0)
            }
        }

    override fun getItemCount(): Int = if (state.hasIndicator) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(layout(), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = bindLoadMore(holder.itemView, state, onRetry)

    class Holder(view: View) : RecyclerView.ViewHolder(view)
}

internal val LoadMoreState.hasIndicator: Boolean
    get() = this == LoadMoreState.Loading || this is LoadMoreState.Failed

internal fun bindLoadMore(view: View, state: LoadMoreState, onRetry: () -> Unit) {
    val failed = state is LoadMoreState.Failed
    val retry = view.findViewById<View>(R.id.vrsl_retry)
    view.findViewById<View>(R.id.vrsl_progress)?.isVisible = !failed
    retry?.isVisible = failed
    val target = retry ?: view
    target.setOnClickListener { onRetry() }
    target.isClickable = failed
}
