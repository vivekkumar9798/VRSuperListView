package io.github.vivekkumar9798.superlist.compose.accessibility

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics

internal val LocalRowActions = compositionLocalOf<List<CustomAccessibilityAction>> { emptyList() }

@Composable
public fun Modifier.superListRowActions(): Modifier {
    val actions = LocalRowActions.current
    return if (actions.isEmpty()) this else semantics { customActions = actions }
}

internal fun Modifier.rowActions(actions: List<CustomAccessibilityAction>): Modifier =
    if (actions.isEmpty()) this else semantics(mergeDescendants = true) { customActions = actions }
