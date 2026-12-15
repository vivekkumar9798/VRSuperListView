package io.github.vivekkumar9798.superlist.view.expansion

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import io.github.vivekkumar9798.superlist.expansion.ExpansionState
import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import io.github.vivekkumar9798.superlist.view.adapter.fillStaggeredRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

public class ExpandableAdapter<G : Any, C : Any, GB : ViewBinding, CB : ViewBinding>(
    public val expansion: ExpansionState = ExpansionState(),
    private val groupId: (G) -> Any,
    private val childrenOf: (G) -> List<C>,
    childId: (C) -> Any,
    private val inflateGroup: (inflater: LayoutInflater, parent: ViewGroup) -> GB,
    private val inflateChild: (inflater: LayoutInflater, parent: ViewGroup) -> CB,
    private val bindGroup: (binding: GB, group: G, expanded: Boolean) -> Unit,
    private val bindChild: (binding: CB, group: G, child: C) -> Unit,
    private val onChildClick: ((group: G, child: C) -> Unit)? = null,
) : RecyclerView.Adapter<BindingListAdapter.Holder<ViewBinding>>() {

    private val rows = AsyncListDiffer(this, ExpandableRowDiff<G, C>(groupId, childId))
    private var groups: List<G> = emptyList()
    private var collecting: Job? = null
    private val windowListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = startCollecting()

        override fun onViewDetachedFromWindow(v: View) = stopCollecting()
    }
    internal var onEvent: (SuperListEvent) -> Unit = {}

    public fun submitGroups(groups: List<G>) {
        this.groups = groups.toList()
        refresh()
    }

    public fun isGroup(position: Int): Boolean = rows.currentList[position] is ExpandableRow.Group

    public fun groupAt(position: Int): G = rows.currentList[position].group

    public fun childAt(position: Int): C? = (rows.currentList[position] as? ExpandableRow.Child)?.child

    public fun expandAll(): Unit = expansion.expandAll(groups.map(groupId))

    public fun collapseAll(): Unit = expansion.collapseAll()

    override fun getItemCount(): Int = rows.currentList.size

    override fun getItemViewType(position: Int): Int = if (isGroup(position)) GROUP else CHILD

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BindingListAdapter.Holder<ViewBinding> {
        val inflater = LayoutInflater.from(parent.context)
        val binding = if (viewType == GROUP) inflateGroup(inflater, parent) else inflateChild(inflater, parent)
        val holder = BindingListAdapter.Holder<ViewBinding>(binding)
        if (viewType == GROUP || onChildClick != null) {
            binding.root.setOnClickListener { click(holder.bindingAdapterPosition) }
        }
        return holder
    }

    @Suppress("UNCHECKED_CAST")
    override fun onBindViewHolder(holder: BindingListAdapter.Holder<ViewBinding>, position: Int) {
        when (val row = rows.currentList[position]) {
            is ExpandableRow.Group -> {
                holder.fillStaggeredRow()
                bindGroup(holder.binding as GB, row.group, row.expanded)
            }
            is ExpandableRow.Child -> bindChild(holder.binding as CB, row.group, row.child)
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        recyclerView.addOnAttachStateChangeListener(windowListener)
        if (recyclerView.isAttachedToWindow) startCollecting()
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        recyclerView.removeOnAttachStateChangeListener(windowListener)
        stopCollecting()
    }

    private fun startCollecting() {
        collecting?.cancel()
        collecting = CoroutineScope(Dispatchers.Main.immediate).launch {
            expansion.expandedIds.collect { refresh() }
        }
    }

    private fun stopCollecting() {
        collecting?.cancel()
        collecting = null
    }

    internal fun click(position: Int) {
        when (val row = rows.currentList.getOrNull(position)) {
            is ExpandableRow.Group -> {
                val id = groupId(row.group)
                expansion.toggle(id)
                onEvent(SuperListEvent.GroupToggled(id, expansion.isExpanded(id)))
            }
            is ExpandableRow.Child -> {
                onEvent(SuperListEvent.ItemClicked(position, row.child))
                onChildClick?.invoke(row.group, row.child)
            }
            null -> Unit
        }
    }

    private fun refresh() {
        val open = expansion.expandedIds.value
        rows.submitList(
            buildList {
                for (group in groups) {
                    val expanded = groupId(group) in open
                    add(ExpandableRow.Group(group, expanded))
                    if (expanded) childrenOf(group).forEach { add(ExpandableRow.Child(group, it)) }
                }
            },
        )
    }

    private companion object {
        const val GROUP = 0
        const val CHILD = 1
    }
}
