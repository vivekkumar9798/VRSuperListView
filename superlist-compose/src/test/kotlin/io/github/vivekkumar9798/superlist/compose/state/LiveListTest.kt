package io.github.vivekkumar9798.superlist.compose.state

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRExpandableList
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.expansion.ExpansionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LiveListTest {
    @get:Rule val rule = createComposeRule()

    private val controller = SuperListController().apply { showItems(isEmpty = false) }

    @Test fun `a mutable state list updates on screen`() {
        val items = mutableStateListOf("a")
        rule.setContent { VRSuperList(items, { it }, controller = controller) { _, item -> Text(item) } }
        rule.runOnIdle { items += "b" }
        rule.onNodeWithText("b").assertIsDisplayed()
        rule.runOnIdle { items.removeAt(0) }
        rule.onNodeWithText("a").assertDoesNotExist()
    }

    @Test fun `mutable groups update on screen`() {
        val groups = mutableStateListOf(1)
        rule.setContent {
            VRExpandableList(
                groups = groups,
                groupKey = { it },
                childrenOf = { listOf("child $it") },
                childKey = { it },
                controller = controller,
                groupContent = { group, _, _ -> Text("group $group") },
                childContent = { _, child -> Text(child) },
            )
        }
        rule.runOnIdle { groups += 2 }
        rule.onNodeWithText("group 2").assertIsDisplayed()
    }

    @Test fun `groups slide when one opens`() {
        val expansion = ExpansionState()
        rule.setContent {
            VRExpandableList(
                groups = listOf(1, 2),
                groupKey = { it },
                childrenOf = { listOf("child $it") },
                childKey = { it },
                expansion = expansion,
                controller = controller,
                groupContent = { group, _, _ -> Text("group $group", Modifier.height(50.dp)) },
                childContent = { _, child -> Text(child, Modifier.height(50.dp)) },
            )
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { expansion.expand(1) }
        repeat(6) { rule.mainClock.advanceTimeByFrame() }
        val top = rule.onNodeWithText("group 2").getUnclippedBoundsInRoot().top.value
        assertTrue("top is $top", top > 50f && top < 99f)
    }

    @Test fun `opening and closing the keyboard returns to the same row`() {
        var height by mutableStateOf(400.dp)
        val listState = LazyListState(20, 0)
        rule.setContent {
            VRSuperList(
                items = (0..99).toList(),
                key = { it },
                modifier = Modifier.size(300.dp, height),
                controller = controller,
                listState = listState,
                stackFromEnd = true,
            ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(50.dp)) }
        }
        rule.waitForIdle()
        rule.runOnIdle { listState.requestScrollToItem(20) }
        rule.waitForIdle()
        height = 200.dp
        rule.waitForIdle()
        assertEquals(24, listState.firstVisibleItemIndex)
        height = 400.dp
        rule.waitForIdle()
        assertEquals(20, listState.firstVisibleItemIndex)
    }

    @Test fun `rows that arrive a moment late keep the place and never show empty`() {
        var items by mutableStateOf(emptyList<Int>())
        val listState = LazyListState(50, 0)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                listState = listState,
                empty = { Text("Nothing") },
            ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(50.dp)) }
        }
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithText("Nothing").assertDoesNotExist()
        rule.runOnUiThread { items = (0..99).toList() }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(50, listState.firstVisibleItemIndex)
        rule.onNodeWithText("Row 50").assertIsDisplayed()
    }

    @Test fun `a list that stays without rows becomes empty`() {
        rule.setContent {
            VRSuperList(emptyList<Int>(), { it }, controller = controller, empty = { Text("Nothing") }) { _, _ -> }
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Nothing").assertIsDisplayed()
    }
}
