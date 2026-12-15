package io.github.vivekkumar9798.superlist.compose.swipe

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SwipeToDismissItemTest {
    @get:Rule val rule = createComposeRule()
    private var calls = 0

    private fun setItem(enabled: Boolean = true) = rule.setContent {
        SwipeToDismissItem(onDismiss = { calls++; false }, modifier = Modifier.size(300.dp, 50.dp), enabled = enabled) {
            Text("Row", Modifier.fillMaxWidth().height(50.dp).testTag("row"))
        }
    }

    private fun swipe(tag: String) {
        rule.onNodeWithTag(tag, useUnmergedTree = true).performTouchInput { swipeLeft() }
        rule.waitForIdle()
    }

    @Test fun `declined swipe calls back once and slides back`() {
        setItem()
        swipe("row")
        assertEquals(1, calls)
        rule.onNodeWithTag("row", useUnmergedTree = true).assertLeftPositionInRootIsEqualTo(0.dp)
        swipe("row")
        assertEquals(2, calls)
    }

    @Test fun `disabled item cannot be dismissed`() {
        setItem(enabled = false)
        swipe("row")
        assertEquals(0, calls)
    }

    @Test fun `row brought back by undo is visible again`() {
        var items by mutableStateOf(listOf(1, 2, 3))
        val controller = SuperListController()
        rule.setContent {
            VRSuperList(items, key = { it }, modifier = Modifier.size(300.dp, 400.dp), controller = controller) { _, item ->
                SwipeToDismissItem(onDismiss = { calls++; items = items - item; true }) {
                    Text("Row $item", Modifier.fillMaxWidth().height(50.dp).testTag("row$item"))
                }
            }
        }
        controller.showItems(isEmpty = false)
        rule.waitForIdle()
        swipe("row2")
        rule.onNodeWithText("Row 2").assertDoesNotExist()
        items = listOf(1, 2, 3)
        rule.waitForIdle()
        rule.onNodeWithText("Row 2").assertIsDisplayed()
        rule.onNodeWithTag("row2", useUnmergedTree = true).assertLeftPositionInRootIsEqualTo(0.dp)
        assertEquals(1, calls)
    }
}
