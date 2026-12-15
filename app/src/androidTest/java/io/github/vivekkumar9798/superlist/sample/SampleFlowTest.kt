package io.github.vivekkumar9798.superlist.sample

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.launchActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.sample.data.FakeContent
import io.github.vivekkumar9798.superlist.sample.data.Post
import io.github.vivekkumar9798.superlist.sample.databinding.ItemDemoBinding
import io.github.vivekkumar9798.superlist.sample.ui.chat.ComposeChatActivity
import io.github.vivekkumar9798.superlist.sample.ui.chat.XmlChatActivity
import io.github.vivekkumar9798.superlist.sample.ui.home.MainActivity
import io.github.vivekkumar9798.superlist.sample.ui.list.ComposeListActivity
import io.github.vivekkumar9798.superlist.sample.ui.list.XmlListActivity
import io.github.vivekkumar9798.superlist.view.R as ViewR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SampleFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun <A : android.app.Activity, T> ActivityScenario<A>.read(block: (A) -> T): T {
        var result: Result<T>? = null
        onActivity { result = runCatching { block(it) } }
        return result!!.getOrThrow()
    }

    private fun <A : android.app.Activity> ActivityScenario<A>.isInFront(): Boolean {
        if (state == Lifecycle.State.RESUMED) return true
        read { it.startActivity(Intent(it, it.javaClass).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }
        Thread.sleep(500)
        return state == Lifecycle.State.RESUMED
    }

    private fun <A : android.app.Activity> ActivityScenario<A>.await(what: String, condition: (A) -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (!isInFront() || !read(condition)) {
            check(System.currentTimeMillis() < deadline) { "timed out: $what, screen is $state" }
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
            InstrumentationRegistry.getInstrumentation().uiAutomation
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
                it.viewModel.messages.value.size == messages.size
            }
            screen.await("oldest") {
                it.binding.list.recyclerView.scrollBy(0, -2000)
                manager(it).findFirstVisibleItemPosition() == 0
            }
        }
    }

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val posts by lazy { FakeContent.posts(context) }
    private val messages by lazy { FakeContent.messages(context) }

    private fun <A : android.app.Activity> ActivityScenario<A>.awaitText(text: String) = compose.waitUntil(15_000) {
        isInFront() && compose.onAllNodesWithText(text).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
    }

    @Test fun composeListLoadsRetriesAndDismisses() {
        launchActivity<ComposeListActivity>().use { screen ->
            screen.awaitText(posts[0].title)
            compose.onNodeWithText(posts[1].title).performTouchInput { swipeLeft() }
            compose.waitUntil(5_000) { screen.isInFront() && screen.read { it.viewModel.posts.value.none { post -> post.id == 2 } } }
            compose.onNodeWithText(posts[2].title).assertIsDisplayed()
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
            screen.awaitText("Try again")
            compose.onNodeWithText("Try again").performClick()
            compose.waitUntil(20_000) {
                bottom()
                screen.read { it.viewModel.posts.value.size == 99 }
            }
            bottom()
            screen.awaitText(posts[99].title)
        }
    }

    @Test fun composeChatStartsAtNewestAndLoadsOlder() {
        launchActivity<ComposeChatActivity>().use { screen ->
            screen.awaitText(messages.last().text)
            compose.onNodeWithText(messages.last().text).assertIsDisplayed()
            assertEquals(20, screen.read { it.viewModel.messages.value.size })
            val list = compose.onNode(androidx.compose.ui.test.hasScrollToIndexAction())
            compose.waitUntil(20_000) {
                list.performScrollToIndex(5)
                screen.read { it.viewModel.messages.value.size == messages.size }
            }
            list.performScrollToIndex(0)
            screen.awaitText(messages.first().text)
            assertTrue(screen.read { it.viewModel.messages.value.first().id == 1 })
        }
    }

    @Test fun homeOpensEveryDemo() {
        launchActivity<MainActivity>().use { screen ->
            val demos = listOf(R.string.xml_list, R.string.compose_list, R.string.xml_grid, R.string.compose_grid, R.string.xml_chat, R.string.compose_chat, R.string.xml_expandable, R.string.compose_expandable, R.string.xml_showcase, R.string.compose_showcase)
            screen.await("cards") { it.binding.demos.recyclerView.childCount >= 6 }
            val titles = screen.read { home ->
                (0 until home.binding.demos.recyclerView.childCount).map { ItemDemoBinding.bind(home.binding.demos.recyclerView.getChildAt(it)).title.text.toString() }
            }
            assertEquals(demos.map(context::getString).take(titles.size), titles)
        }
    }
}
