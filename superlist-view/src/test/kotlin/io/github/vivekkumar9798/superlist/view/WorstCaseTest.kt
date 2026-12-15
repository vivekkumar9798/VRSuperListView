package io.github.vivekkumar9798.superlist.view

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.Edge.BOTTOM
import io.github.vivekkumar9798.superlist.model.Edge.TOP
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorstCaseTest {
    private val activity = newActivity()
    private val adapter = rowAdapter()
    private var calls = 0
    private val list = VRSuperListView(activity).also {
        it.setAdapter(adapter)
        activity.setContentView(it)
        idle()
    }
    private val state get() = list.controller.state.value

    private fun show(range: IntRange) {
        adapter.submitAndWait(rows(range))
        list.controller.showItems(isEmpty = range.isEmpty())
        idle()
    }

    private fun click(id: Int) = list.findViewById<View>(id).performClick()

    @Test fun `retry tapped twice loads once`() {
        list.setOnRetryListener { calls++ }
        list.controller.showError(); idle()
        click(R.id.vrsl_retry)
        click(R.id.vrsl_retry)
        assertEquals(1, calls)
    }

    @Test fun `page retry tapped twice loads once`() {
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        show(1..5)
        list.controller.loadMoreFailed(BOTTOM); idle()
        val retry = list.recyclerView.rowAt(5).findViewById<View>(R.id.vrsl_retry)
        retry.performClick()
        retry.performClick()
        assertEquals(2, calls)
    }

    @Test fun `click after a delete reports the new position`() {
        val clicked = mutableListOf<Int>()
        list.setOnItemClickListener { clicked += adapter.currentList[it].id }
        show(1..5)
        adapter.submitAndWait(rows(3..5))
        list.recyclerView.rowAt(0).performClick()
        assertEquals(listOf(3), clicked)
    }

    @Test fun `click works while the row is animating`() {
        val clicked = mutableListOf<Int>()
        list.itemAnimation = ItemAnimation.FLIP
        list.setOnItemClickListener { clicked += it }
        show(1..5)
        list.recyclerView.rowAt(1).performClick()
        assertEquals(listOf(1), clicked)
    }

    @Test fun `clicking the page loader does not report an item`() {
        list.setOnItemClickListener { calls++ }
        list.setOnLoadMoreListener(BOTTOM) { }
        show(1..5)
        list.recyclerView.rowAt(5).performClick()
        assertEquals(0, calls)
    }

    @Test fun `refresh during load more drops the page`() {
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        show(1..50)
        list.recyclerView.jumpTo(49)
        assertEquals(LoadMoreState.Loading, state.bottom)
        assertTrue(list.controller.beginRefresh())
        assertFalse(list.controller.beginRefresh())
        idle()
        assertEquals(50, list.recyclerView.adapter!!.itemCount)
        list.controller.loadMoreSucceeded(BOTTOM, addedCount = 0)
        assertEquals(LoadMoreState.Idle, state.bottom)
    }

    @Test fun `refresh from empty and error recovers`() {
        for (start in listOf<() -> Unit>({ list.controller.showItems(isEmpty = true) }, { list.controller.showError() })) {
            start(); idle()
            assertTrue(list.controller.beginRefresh())
            show(1..3)
            assertEquals(ContentState.Content, state.content)
            assertTrue(list.recyclerView.rowAt(0).isShown)
            assertFalse(list.swipeRefreshLayout.isRefreshing)
            adapter.submitAndWait(emptyList())
        }
    }

    @Test fun `refresh to a shorter list while scrolled deep`() {
        show(1..200)
        list.recyclerView.jumpTo(190)
        list.controller.beginRefresh()
        show(1..3)
        assertTrue(list.recyclerView.rowAt(0).isShown)
    }

    @Test fun `page arriving after every row was deleted is shown`() {
        list.setOnLoadMoreListener(BOTTOM) { calls++ }
        show(1..5)
        adapter.submitAndWait(emptyList()); idle()
        assertEquals(ContentState.Empty, state.content)
        adapter.submitAndWait(rows(6..10))
        list.controller.loadMoreSucceeded(BOTTOM, addedCount = 5); idle()
        assertEquals(ContentState.Content, state.content)
        assertTrue(list.recyclerView.rowAt(0).isShown)
    }

    @Test fun `changes made while detached appear after reattaching`() {
        show(1..3)
        val parent = list.parent as ViewGroup
        parent.removeView(list)
        list.controller.showError(); list.controller.showLoading(); list.controller.showError()
        parent.addView(list); idle()
        assertFalse(list.recyclerView.isShown)
        list.controller.showItems(isEmpty = false); idle()
        assertTrue(list.recyclerView.rowAt(0).isShown)
    }

    @Test fun `replacing the adapter lets go of the old one`() {
        show(1..3)
        val next = rowAdapter()
        list.setAdapter(next)
        assertFalse(adapter.hasObservers())
        next.submitAndWait(rows(1..7)); idle()
        assertEquals(7, list.recyclerView.adapter!!.itemCount)
        list.setAdapter(null)
        assertFalse(next.hasObservers())
        list.setAdapter(next); idle()
        assertTrue(list.recyclerView.rowAt(0).isShown)
    }

    @Test fun `hundreds of random actions leave a correct list`() {
        for (seed in 1..6) {
            val random = Random(seed)
            val fresh = rowAdapter()
            var data = (1..20).map { Row(it) }
            var nextId = 1000
            list.setAdapter(fresh)
            list.itemAnimation = ItemAnimation.entries[seed % ItemAnimation.entries.size]
            list.spanCount = if (seed % 2 == 0) 2 else 1
            Edge.entries.forEach { edge -> list.setOnLoadMoreListener(edge) { } }
            list.enableSwipeToDismiss { true }
            list.setDivider(Color.RED, heightDp = 2f)
            list.controller.showLoading()
            fresh.submitList(data)
            list.controller.showItems(isEmpty = false)
            repeat(250) {
                val page = List(random.nextInt(0, 8)) { Row(nextId++) }
                when (random.nextInt(15)) {
                    0 -> list.controller.beginRefresh()
                    1 -> list.controller.showError()
                    2 -> { data = page; fresh.submitList(data); list.controller.showItems(data.isEmpty()) }
                    3 -> { data = data + page; fresh.submitList(data); list.controller.loadMoreSucceeded(BOTTOM, page.size) }
                    4 -> { data = page + data; fresh.submitList(data); list.controller.loadMoreSucceeded(TOP, page.size) }
                    5 -> list.controller.loadMoreFailed(if (random.nextBoolean()) TOP else BOTTOM)
                    6 -> if (data.isNotEmpty()) { data = data - data.random(random); fresh.submitList(data) }
                    7 -> { data = data.shuffled(random); fresh.submitList(data) }
                    8 -> if (data.isNotEmpty()) list.recyclerView.scrollToPosition(random.nextInt(data.size))
                    9 -> list.recyclerView.scrollBy(0, random.nextInt(-800, 800))
                    10 -> Edge.entries.forEach { list.controller.retryLoadMore(it) }
                    12 -> list.setItemElevation(random.nextInt(6).toFloat())
                    13 -> listOf(list::showDivider, list::hideDivider, list::goneDivider).random(random)()
                    14 -> if (random.nextBoolean()) list.hideEmptyView() else list.showEmptyView()
                    11 -> { data = data.map { if (random.nextBoolean()) it.copy(text = "edited") else it }; fresh.submitList(data) }
                }
                if (random.nextInt(3) == 0) idle()
            }
            data = data + Row(nextId)
            fresh.submitAndWait(data)
            list.controller.showItems(isEmpty = false)
            repeat(40) { idle() }
            assertEquals("seed $seed", data, fresh.currentList)
            assertEquals("seed $seed", ContentState.Content, state.content)
            val rows = list.recyclerView
            assertTrue("seed $seed", rows.childCount > 0)
            for (index in 0 until rows.childCount) {
                val row = rows.getChildAt(index)
                if (rows.getChildAdapterPosition(row) == RecyclerView.NO_POSITION) continue
                assertEquals("seed $seed row $index", listOf(1f, 0f, 1f), listOf(row.alpha, row.translationY, row.scaleX))
            }
        }
    }
}
