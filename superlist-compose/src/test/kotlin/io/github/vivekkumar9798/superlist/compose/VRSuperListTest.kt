package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VRSuperListTest {
    @get:Rule val rule = createComposeRule()

    private val controller = SuperListController()
    private val listState = LazyListState()
    private var items by mutableStateOf(listOf<Int>())
    private var onBottom by mutableStateOf<(() -> Unit)?>(null)
    private var onTop by mutableStateOf<(() -> Unit)?>(null)
    private var onRetry: (() -> Unit)? = null
    private var onRefresh: (() -> Unit)? = null
    private var calls = 0

    private fun setList(stackFromEnd: Boolean = false) = rule.setContent {
        VRSuperList(
            items = items,
            key = { it },
            modifier = Modifier.size(300.dp, 400.dp).testTag("list"),
            controller = controller,
            listState = listState,
            stackFromEnd = stackFromEnd,
            onRefresh = onRefresh,
            onRetry = onRetry,
            onLoadMoreTop = onTop,
            onLoadMoreBottom = onBottom,
        ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(50.dp)) }
    }

    private fun show(range: IntRange) {
        items = range.toList()
        controller.showItems(isEmpty = false)
        rule.waitForIdle()
    }

    private fun scrollTo(index: Int) {
        rule.runOnIdle { runBlocking { listState.scrollToItem(index) } }
        rule.waitForIdle()
    }

    @Test fun `shows one state at a time`() {
        setList()
        rule.onNodeWithTag("list").assertIsDisplayed()
        show(1..3)
        rule.onNodeWithText("Row 1").assertIsDisplayed()
        items = emptyList()
        rule.onNodeWithText("Nothing here yet").assertIsDisplayed()
        rule.onNodeWithText("Row 1").assertDoesNotExist()
        controller.showError()
        rule.onNodeWithText("Something went wrong").assertIsDisplayed()
        rule.onNodeWithText("Nothing here yet").assertDoesNotExist()
        controller.showLoading()
        rule.onNodeWithText("Something went wrong").assertDoesNotExist()
    }

    @Test fun `duplicate keys do not crash`() {
        setList()
        items = listOf(1, 2, 2, 3)
        controller.showItems(isEmpty = false)
        rule.waitForIdle()
        assertEquals(3, listState.layoutInfo.totalItemsCount)
        rule.onAllNodesWithText("Row 2").fetchSemanticsNodes().also { assertEquals(1, it.size) }
    }

    @Test fun `loads near the bottom once`() {
        onBottom = { calls++ }
        setList()
        show(1..50)
        assertEquals(0, calls)
        scrollTo(49)
        scrollTo(48)
        assertEquals(1, calls)
    }

    @Test fun `short first page loads more`() {
        onBottom = { calls++ }
        setList()
        show(1..3)
        assertEquals(1, calls)
    }

    @Test fun `does not loop before rows arrive`() {
        onBottom = { calls++ }
        setList()
        show(1..50)
        scrollTo(49)
        controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = 10)
        scrollTo(48)
        assertEquals(1, calls)
        items = (1..60).toList()
        rule.waitForIdle()
        scrollTo(59)
        assertEquals(2, calls)
    }

    @Test fun `failure shows retry`() {
        onBottom = { calls++ }
        setList()
        show(1..50)
        scrollTo(49)
        controller.loadMoreFailed(Edge.BOTTOM)
        scrollTo(50)
        assertEquals(1, calls)
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        assertEquals(2, calls)
        assertEquals(LoadMoreState.Loading, controller.state.value.bottom)
    }

    @Test fun `prepend keeps the row in place`() {
        onTop = { calls++ }
        setList(stackFromEnd = true)
        show(101..150)
        scrollTo(5)
        assertEquals(1, calls)
        val before = listState.layoutInfo.visibleItemsInfo.first().let { it.key to it.offset }
        items = (81..150).toList()
        controller.loadMoreSucceeded(Edge.TOP, addedCount = 20)
        rule.waitForIdle()
        assertEquals(before, listState.layoutInfo.visibleItemsInfo.first().let { it.key to it.offset })
        assertEquals(25, listState.firstVisibleItemIndex)
    }

    @Test fun `stackFromEnd starts at the last row`() {
        onTop = { calls++ }
        setList(stackFromEnd = true)
        show(1..50)
        rule.onNodeWithText("Row 50").assertIsDisplayed()
        assertEquals(0, calls)
    }

    @Test fun `retry shows loading and calls back`() {
        onRetry = { calls++ }
        setList()
        controller.showError()
        rule.onNodeWithText("Try again").performClick()
        assertEquals(1, calls)
        assertEquals(ContentState.Loading, controller.state.value.content)
    }

    @Test fun `retry button is hidden without a callback`() {
        setList()
        controller.showError()
        rule.onNodeWithText("Try again").assertDoesNotExist()
    }

    @Test fun `latest callback is used`() {
        var late = 0
        onBottom = { calls++ }
        setList()
        show(1..50)
        onBottom = { late++ }
        scrollTo(49)
        assertEquals(0 to 1, calls to late)
    }

    @Test fun `empty list can be pulled to refresh`() {
        onRefresh = { calls++ }
        setList()
        controller.showItems(isEmpty = true)
        rule.onNodeWithTag("list").performTouchInput { swipeDown() }
        rule.waitForIdle()
        assertEquals(1, calls)
        assertTrue(controller.state.value.isRefreshing)
    }

    @Test fun `top indicator waits until the first row is visible`() {
        onTop = { calls++ }
        setList(stackFromEnd = true)
        show(1..50)
        scrollTo(15)
        assertEquals(LoadMoreState.Loading, controller.state.value.top)
        rule.onNodeWithContentDescription("Loading").assertDoesNotExist()
        scrollTo(0)
        rule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }
}
