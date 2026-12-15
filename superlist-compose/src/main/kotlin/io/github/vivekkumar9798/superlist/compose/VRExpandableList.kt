package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.expansion.rememberExpansionState
import io.github.vivekkumar9798.superlist.compose.state.SuperListDefaults
import io.github.vivekkumar9798.superlist.compose.state.rememberSuperListController
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.expansion.ExpansionState
import io.github.vivekkumar9798.superlist.log.SuperListEvent

@Composable
public fun <G : Any, C : Any> VRExpandableList(
    groups: List<G>,
    groupKey: (G) -> Any,
    childrenOf: (G) -> List<C>,
    childKey: (C) -> Any,
    modifier: Modifier = Modifier,
    expansion: ExpansionState = rememberExpansionState(),
    controller: SuperListController = rememberSuperListController(),
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    itemAnimation: ItemAnimation = ItemAnimation.NONE,
    onRefresh: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onLoadMoreBottom: (() -> Unit)? = null,
    loading: @Composable () -> Unit = { SuperListDefaults.Loading() },
    empty: @Composable () -> Unit = { SuperListDefaults.Empty() },
    error: @Composable (cause: Throwable?, retry: () -> Unit) -> Unit = { _, retry ->
        SuperListDefaults.Error(onRetry = retry.takeIf { onRetry != null })
    },
    groupContent: @Composable (group: G, expanded: Boolean, toggle: () -> Unit) -> Unit,
    childContent: @Composable (group: G, child: C) -> Unit,
) {
    val open by expansion.expandedIds.collectAsState()
    val currentChildrenOf by rememberUpdatedState(childrenOf)
    val rows by remember(groups, open) {
        derivedStateOf {
            groups.flatMap { group ->
                val id = groupKey(group)
                val expanded = id in open
                val children = if (expanded) currentChildrenOf(group) else emptyList()
                listOf(ExpandableRow<G, C>("group/$id", group, expanded, null)) +
                    children.map { ExpandableRow("child/${"$id".length}/$id/${childKey(it)}", group, expanded, it) }
            }
        }
    }
    CompositionLocalProvider(LocalSlidingRows provides (itemAnimation == ItemAnimation.NONE)) {
        VRSuperList(
            items = rows,
            key = { it.key },
            modifier = modifier,
            controller = controller,
            listState = listState,
            contentPadding = contentPadding,
            verticalArrangement = verticalArrangement,
            itemAnimation = itemAnimation,
            contentType = { it.child == null },
            onRefresh = onRefresh,
            onRetry = onRetry,
            onLoadMoreBottom = onLoadMoreBottom,
            loading = loading,
            empty = empty,
            error = error,
        ) { _, row ->
            CompositionLocalProvider(LocalSlidingRows provides false) {
                if (row.child == null) {
                    groupContent(row.group, row.expanded) {
                        val id = groupKey(row.group)
                        expansion.toggle(id)
                        controller.log(SuperListEvent.GroupToggled(id, expansion.isExpanded(id)))
                    }
                } else {
                    childContent(row.group, row.child)
                }
            }
        }
    }
}

private data class ExpandableRow<G : Any, C : Any>(
    val key: String,
    val group: G,
    val expanded: Boolean,
    val child: C?,
) {
    override fun toString(): String = (child ?: group).toString()
}
