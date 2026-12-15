package io.github.vivekkumar9798.superlist.compose.expansion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.vivekkumar9798.superlist.expansion.ExpansionState

@Composable
public fun rememberExpansionState(
    singleExpand: Boolean = false,
    initiallyExpanded: Set<Any> = emptySet(),
): ExpansionState = rememberSaveable(
    singleExpand,
    saver = listSaver<ExpansionState, Any>(
        save = { it.expandedIds.value.toList() },
        restore = { ExpansionState(singleExpand, it.toSet()) },
    ),
) { ExpansionState(singleExpand, initiallyExpanded) }
