package io.github.vivekkumar9798.superlist.expansion

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

public class ExpansionState(
    public val singleExpand: Boolean = false,
    initiallyExpanded: Set<Any> = emptySet(),
) {
    private val ids = MutableStateFlow(limit(initiallyExpanded))

    public val expandedIds: StateFlow<Set<Any>> = ids.asStateFlow()

    public fun isExpanded(groupId: Any): Boolean = groupId in ids.value

    public fun toggle(groupId: Any): Unit = ids.update { if (groupId in it) it - groupId else it.opened(groupId) }

    public fun expand(groupId: Any): Unit = ids.update { it.opened(groupId) }

    public fun collapse(groupId: Any): Unit = ids.update { it - groupId }

    public fun expandAll(groupIds: Collection<Any>): Unit = ids.update { limit(it + groupIds, groupIds) }

    public fun collapseAll() {
        ids.value = emptySet()
    }

    private fun Set<Any>.opened(groupId: Any): Set<Any> = if (singleExpand) setOf(groupId) else this + groupId

    private fun limit(all: Set<Any>, preferred: Collection<Any> = all): Set<Any> =
        if (singleExpand) preferred.take(1).toSet() else all
}
