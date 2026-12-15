package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.swipe.SwipeToDismissItem
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorstCaseTest {
    @get:Rule val rule = createComposeRule()

    private val controller = SuperListController()
    private var items by mutableStateOf(listOf<Int>())
    private var animation by mutableStateOf(ItemAnimation.NONE)
    private var calls = 0

    @Test fun `retry called twice loads once`() {
        lateinit var retryNow: () -> Unit
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                controller = controller,
                onRetry = { calls++ },
                error = { _, retry ->
                    retryNow = retry
                    Button(onClick = retry) { Text("Retry") }
                },
            ) { _, item -> Text("Row $item") }
        }
        controller.showError()
        rule.waitForIdle()
        rule.runOnUiThread {
            retryNow()
            retryNow()
        }
        assertEquals(1, calls)
    }

    @Test fun `click after a delete and during animation hits the right row`() {
        val clicked = mutableListOf<Int>()
        animation = ItemAnimation.POP
        rule.setContent {
            VRSuperList(items, { it }, controller = controller, itemAnimation = animation) { _, item ->
                Text("Row $item", Modifier.fillMaxWidth().height(50.dp).clickable { clicked += item })
            }
        }
        items = (1..5).toList()
        controller.showItems(isEmpty = false)
        rule.mainClock.autoAdvance = false
        repeat(4) { rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithText("Row 1").performClick()
        rule.mainClock.autoAdvance = true
        items = listOf(3, 4, 5)
        rule.onNodeWithText("Row 3").performClick()
        rule.waitForIdle()
        assertEquals(listOf(1, 3), clicked)
    }

    @Test fun `chat keeps its place after recreation`() {
        val tester = StateRestorationTester(rule)
        items = (1..50).toList()
        controller.showItems(isEmpty = false)
        lateinit var listState: LazyListState
        tester.setContent {
            listState = androidx.compose.foundation.lazy.rememberLazyListState()
            VRSuperList(
                items = items,
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                listState = listState,
                stackFromEnd = true,
            ) { _, item -> Text("Row $item", Modifier.height(50.dp)) }
        }
        rule.runOnIdle { runBlocking { listState.scrollToItem(20) } }
        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        assertEquals(20, listState.firstVisibleItemIndex)
    }

    @Test fun `hundreds of random actions leave a correct list`() {
        val listState = LazyListState()
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                listState = listState,
                itemAnimation = animation,
                onRefresh = { },
                onLoadMoreTop = { },
                onLoadMoreBottom = { },
            ) { _, item -> SwipeToDismissItem({ true }) { Text("Row $item", Modifier.fillMaxWidth().height(50.dp)) } }
        }
        val random = Random(7)
        var nextId = 1000
        items = (1..20).toList()
        controller.showItems(isEmpty = false)
        repeat(300) {
            val page = List(random.nextInt(0, 8)) { nextId++ }
            when (random.nextInt(11)) {
                0 -> controller.beginRefresh()
                1 -> controller.showError()
                2 -> { items = page; controller.showItems(page.isEmpty()) }
                3 -> { items = items + page; controller.loadMoreSucceeded(Edge.BOTTOM, page.size) }
                4 -> { items = page + items; controller.loadMoreSucceeded(Edge.TOP, page.size) }
                5 -> controller.loadMoreFailed(if (random.nextBoolean()) Edge.TOP else Edge.BOTTOM)
                6 -> if (items.isNotEmpty()) items = items - items.random(random)
                7 -> items = items.shuffled(random) + items.take(2)
                8 -> if (items.isNotEmpty() && controller.state.value.content == ContentState.Content) {
                    rule.waitForIdle()
                    rule.runOnUiThread { listState.requestScrollToItem(random.nextInt(items.size)) }
                }
                9 -> Edge.entries.forEach { controller.retryLoadMore(it) }
                10 -> animation = ItemAnimation.entries.random(random)
            }
            if (random.nextInt(3) == 0) rule.waitForIdle()
        }
        items = listOf(-1) + items
        controller.showItems(isEmpty = false)
        rule.waitForIdle()
        rule.runOnUiThread { listState.requestScrollToItem(0) }
        rule.onNodeWithText("Row -1").assertIsDisplayed()
        assertEquals(ContentState.Content, controller.state.value.content)
        assertTrue(listState.layoutInfo.totalItemsCount >= items.distinct().size)
    }
}
