package io.github.vivekkumar9798.superlist.compose.accessibility

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.compose.swipe.SwipeToDismissItem
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.log.SuperListLogger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RowActionsTest {
    @get:Rule val rule = createComposeRule()

    private var items by mutableStateOf(listOf("a", "b", "c"))
    private val events = mutableListOf<SuperListEvent>()
    private val controller = SuperListController().apply { showItems(isEmpty = false) }

    private fun actions(row: String) = rule.onNodeWithText(row).fetchSemanticsNode()
        .config.getOrNull(SemanticsActions.CustomActions).orEmpty()

    private fun run(row: String, label: String) {
        val action = actions(row).single { it.label == label }
        rule.runOnIdle { action.action() }
        rule.waitForIdle()
    }

    @Test fun `a row can be removed without a swipe`() {
        controller.logger = SuperListLogger(events::add)
        rule.setContent {
            VRSuperList(items, { it }, controller = controller) { _, item ->
                SwipeToDismissItem(onDismiss = { items = items - item; true }) { Text(item) }
            }
        }
        run("b", "Remove")
        assertEquals(listOf("a", "c"), items)
        assertEquals(listOf<SuperListEvent>(SuperListEvent.ItemDismissed(1, "b", accepted = true)), events)
    }

    @Test fun `a disabled swipe offers no action`() {
        rule.setContent { SwipeToDismissItem(onDismiss = { true }, enabled = false) { Text("a") } }
        assertEquals(0, actions("a").size)
    }

    @Test fun `rows can be moved without a drag`() {
        controller.logger = SuperListLogger(events::add)
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                controller = controller,
                onMove = { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } },
            ) { _, item -> Text(item) }
        }
        assertEquals(listOf("Move down"), actions("a").map { it.label })
        assertEquals(listOf("Move up"), actions("c").map { it.label })
        run("a", "Move down")
        assertEquals(listOf("b", "a", "c"), items)
        assertEquals(listOf<SuperListEvent>(SuperListEvent.ItemMoved(0, 1)), events)
    }

    @Test fun `moves skip rows that stay in place`() {
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                controller = controller,
                isStickyHeader = { it == "b" },
                onMove = { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } },
            ) { _, item -> Text(item) }
        }
        assertEquals(0, actions("b").size)
        run("c", "Move up")
        assertEquals(listOf("c", "a", "b"), items)
    }

    @Test fun `a clickable row carries the actions itself`() {
        rule.setContent {
            VRSuperList(items, { it }, controller = controller) { _, item ->
                SwipeToDismissItem(onDismiss = { items = items - item; true }) {
                    Text(item, Modifier.fillMaxWidth().height(50.dp).clickable { }.superListRowActions())
                }
            }
        }
        rule.onNodeWithText("a").assertHasClickAction()
        run("a", "Remove")
        assertEquals(listOf("b", "c"), items)
    }
}
