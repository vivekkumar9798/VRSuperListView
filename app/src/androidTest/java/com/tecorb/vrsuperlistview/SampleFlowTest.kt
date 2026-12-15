package com.tecorb.vrsuperlistview

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.launchActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.vivekkumar9798.superlist.LoadMoreState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import io.github.vivekkumar9798.superlist.view.R as ViewR

@RunWith(AndroidJUnit4::class)
class SampleFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun <A : android.app.Activity, T> ActivityScenario<A>.read(block: (A) -> T): T {
        var result: Result<T>? = null
        onActivity { result = runCatching { block(it) } }
        return result!!.getOrThrow()
    }

    private fun <A : android.app.Activity> ActivityScenario<A>.await(what: String, condition: (A) -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (!read(condition)) {
            check(System.currentTimeMillis() < deadline) { "timed out: $what" }
            Thread.sleep(50)
        }
    }

    private val XmlListActivity.rows get() = binding.list.recyclerView
    private val XmlListActivity.dataCount get() = viewModel.posts.value.size

    @Test fun xmlListLoadsRetriesAndDismisses() {
        launchActivity<XmlListActivity>().use { screen ->
            screen.await("page 1") { it.rows.findViewHolderForAdapterPosition(0) != null }
            screen.read { it.viewModel.repository.failNext = true }
            screen.await("failure") {
                it.rows.scrollToPosition(it.rows.adapter!!.itemCount - 1)
                it.viewModel.controller.state.value.bottom is LoadMoreState.Failed
            }
            screen.await("retry button") {
                it.rows.scrollToPosition(it.rows.adapter!!.itemCount - 1)
                it.binding.list.findViewById<android.view.View>(ViewR.id.vrsl_retry)?.performClick() == true
            }
            screen.await("item 100") {
                it.rows.scrollToPosition(it.rows.adapter!!.itemCount - 1)
                it.dataCount == 100 && it.viewModel.controller.state.value.bottom == LoadMoreState.EndReached
            }
            screen.read { it.rows.scrollToPosition(0) }
            screen.await("top row") { it.rows.findViewHolderForAdapterPosition(1) != null }
            val area = screen.read {
                val row = it.rows.findViewHolderForAdapterPosition(1)!!.itemView
                val at = IntArray(2).also(row::getLocationOnScreen)
                intArrayOf(at[0], at[1], row.width, row.height)
            }
            val y = area[1] + area[3] / 2
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("input swipe ${area[0] + area[2] * 8 / 10} $y ${area[0] + area[2] / 10} $y 250").close()
            screen.await("row removed") { it.dataCount == 99 }
            assertEquals(listOf(1, 3), screen.read { it.viewModel.posts.value.take(2).map(Post::id) })
        }
    }

    @Test fun xmlChatStartsAtNewestAndLoadsOlder() {
        launchActivity<XmlChatActivity>().use { screen ->
            fun manager(it: XmlChatActivity) = it.binding.list.recyclerView.layoutManager as LinearLayoutManager
            screen.await("newest") { manager(it).findLastVisibleItemPosition() == it.viewModel.messages.value.lastIndex && it.viewModel.messages.value.isNotEmpty() }
            screen.await("all older") {
                it.binding.list.recyclerView.scrollBy(0, -400)
                it.viewModel.messages.value.size == 100
            }
            screen.await("oldest") {
                it.binding.list.recyclerView.scrollBy(0, -2000)
                manager(it).findFirstVisibleItemPosition() == 0
            }
        }
    }

    private fun awaitText(text: String) =
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test fun composeListLoadsRetriesAndDismisses() {
        launchActivity<ComposeListActivity>().use { screen ->
            awaitText("Post 1")
            compose.onNodeWithText("Post 2").performTouchInput { swipeLeft() }
            compose.waitUntil(5_000) { screen.read { it.viewModel.posts.value.none { post -> post.id == 2 } } }
            compose.onNodeWithText("Post 3").assertIsDisplayed()
            screen.read { it.viewModel.repository.failNext = true }
            fun bottom() = compose.onNodeWithTag("list").let { list ->
                val last = screen.read { it.viewModel.posts.value.lastIndex }
                compose.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(last)
                list.assertExists()
            }
            compose.waitUntil(10_000) {
                bottom()
                screen.read { it.viewModel.controller.state.value.bottom is LoadMoreState.Failed }
            }
            compose.onNode(androidx.compose.ui.test.hasScrollToIndexAction())
                .performScrollToIndex(screen.read { it.viewModel.posts.value.size })
            awaitText("Try again")
            compose.onNodeWithText("Try again").performClick()
            compose.waitUntil(20_000) {
                bottom()
                screen.read { it.viewModel.posts.value.size == 99 }
            }
            bottom()
            awaitText("Post 100")
        }
    }

    @Test fun composeChatStartsAtNewestAndLoadsOlder() {
        launchActivity<ComposeChatActivity>().use { screen ->
            awaitText("Message 100")
            compose.onNodeWithText("Message 100").assertIsDisplayed()
            assertEquals(20, screen.read { it.viewModel.messages.value.size })
            val list = compose.onNode(androidx.compose.ui.test.hasScrollToIndexAction())
            compose.waitUntil(20_000) {
                list.performScrollToIndex(5)
                screen.read { it.viewModel.messages.value.size == 100 }
            }
            list.performScrollToIndex(0)
            awaitText("Message 1")
            assertTrue(screen.read { it.viewModel.messages.value.first().id == 1 })
        }
    }
}
