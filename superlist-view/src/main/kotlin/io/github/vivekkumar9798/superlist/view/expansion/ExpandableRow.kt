package io.github.vivekkumar9798.superlist.view.expansion

import androidx.recyclerview.widget.DiffUtil

internal sealed interface ExpandableRow<G : Any, C : Any> {
    val group: G

    data class Group<G : Any, C : Any>(override val group: G, val expanded: Boolean) : ExpandableRow<G, C>

    data class Child<G : Any, C : Any>(override val group: G, val child: C) : ExpandableRow<G, C>
}

internal class ExpandableRowDiff<G : Any, C : Any>(
    private val groupId: (G) -> Any,
    private val childId: (C) -> Any,
) : DiffUtil.ItemCallback<ExpandableRow<G, C>>() {

    override fun areItemsTheSame(oldItem: ExpandableRow<G, C>, newItem: ExpandableRow<G, C>): Boolean {
        if (groupId(oldItem.group) != groupId(newItem.group)) return false
        return when (oldItem) {
            is ExpandableRow.Group -> newItem is ExpandableRow.Group
            is ExpandableRow.Child -> newItem is ExpandableRow.Child && childId(oldItem.child) == childId(newItem.child)
        }
    }

    override fun areContentsTheSame(oldItem: ExpandableRow<G, C>, newItem: ExpandableRow<G, C>): Boolean =
        oldItem == newItem

    override fun getChangePayload(oldItem: ExpandableRow<G, C>, newItem: ExpandableRow<G, C>): Any = Unit
}
