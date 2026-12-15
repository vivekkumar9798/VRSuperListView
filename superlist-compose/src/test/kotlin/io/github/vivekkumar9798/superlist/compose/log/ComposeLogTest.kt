package io.github.vivekkumar9798.superlist.compose.log

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRExpandableList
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
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class ComposeLogTest {
    @get:Rule val rule = createComposeRule()

    private val events = mutableListOf<SuperListEvent>()
    private val controller = SuperListController().apply { showItems(isEmpty = false) }

    @Test fun `delete and click are logged with the item`() {
        controller.logger = SuperListLogger(events::add)
        rule.setContent {
            VRSuperList(listOf("a", "b"), { it }, controller = controller) { index, item ->
                SwipeToDismissItem(onDismiss = { true }) {
                    Text(
                        text = item,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clickable { controller.log(SuperListEvent.ItemClicked(index, item)) },
                    )
                }
            }
        }
        rule.onNodeWithText("a").performClick()
        rule.onNodeWithText("b").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        val expected = listOf(
            SuperListEvent.ItemClicked(0, "a"),
            SuperListEvent.ItemDismissed(1, "b", accepted = true),
        )
        assertEquals(expected, events)
    }

    @Test fun `groups are logged`() {
        controller.logger = SuperListLogger(events::add)
        rule.setContent {
            VRExpandableList(
                groups = listOf(1),
                groupKey = { it },
                childrenOf = { listOf("child") },
                childKey = { it },
                controller = controller,
                groupContent = { group, _, toggle -> Text("$group", Modifier.clickable(onClick = toggle)) },
                childContent = { _, child -> Text(child) },
            )
        }
        rule.onNodeWithText("1").performClick()
        rule.waitForIdle()
        assertEquals(listOf<SuperListEvent>(SuperListEvent.GroupToggled(1, expanded = true)), events)
    }

    @Test fun `enableLogs prints to logcat`() {
        controller.enableLogs("MyList")
        controller.beginRefresh()
        assertEquals(1, ShadowLog.getLogsForTag("MyList").size)
        controller.disableLogs()
        controller.showItems(isEmpty = false)
        assertEquals(1, ShadowLog.getLogsForTag("MyList").size)
    }
}
