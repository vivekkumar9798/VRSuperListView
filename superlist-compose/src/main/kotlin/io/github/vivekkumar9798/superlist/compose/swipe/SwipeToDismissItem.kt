package io.github.vivekkumar9798.superlist.compose.swipe

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import io.github.vivekkumar9798.superlist.compose.R
import io.github.vivekkumar9798.superlist.compose.accessibility.LocalRowActions
import io.github.vivekkumar9798.superlist.compose.accessibility.rowActions
import io.github.vivekkumar9798.superlist.compose.log.LocalDismissLog
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.filter

@Composable
public fun SwipeToDismissItem(
    onDismiss: () -> Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: @Composable RowScope.() -> Unit = {},
    content: @Composable RowScope.() -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentLog by rememberUpdatedState(LocalDismissLog.current)

    val removeLabel = stringResource(R.string.vrslc_remove)
    val inherited = LocalRowActions.current
    val actions = remember(inherited, removeLabel, enabled) {
        val remove = CustomAccessibilityAction(removeLabel) { currentOnDismiss().also { currentLog(it) } }
        if (enabled) inherited + remove else inherited
    }

    var width by remember { mutableIntStateOf(0) }

    LaunchedEffect(state) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) state.snapTo(SwipeToDismissBoxValue.Settled)
        snapshotFlow { state.isFullySwiped(width) }
            .filter { it }
            .collect {
                val log = currentLog
                val accepted = currentOnDismiss()
                log(accepted)
                if (!accepted) state.slideBack()
            }
    }

    SwipeToDismissBox(
        state = state,
        backgroundContent = background,
        modifier = modifier.onSizeChanged { width = it.width }.rowActions(actions),
        gesturesEnabled = enabled,
        content = { CompositionLocalProvider(LocalRowActions provides actions) { content() } },
    )
}

private fun SwipeToDismissBoxState.isFullySwiped(width: Int): Boolean =
    width > 0 && currentValue != SwipeToDismissBoxValue.Settled && abs(requireOffset()) >= width - 1f

private suspend fun SwipeToDismissBoxState.slideBack() {
    while (currentValue != SwipeToDismissBoxValue.Settled) {
        try {
            reset()
        } catch (_: CancellationException) {
            currentCoroutineContext().ensureActive()
        }
        withFrameNanos { }
    }
}
