package io.github.vivekkumar9798.superlist.compose.reorder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReorderTest {
    @get:Rule val rule = createComposeRule()

    private var items by mutableStateOf((1..5).toList())
    private var clicks = 0

    private fun drag(row: String, rowsDown: Float) = rule.onNodeWithText(row).performTouchInput {
        down(center)
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        repeat(20) { moveBy(Offset(0f, rowsDown * height / 20f)) }
        up()
    }

    private fun start() {
        val controller = SuperListController().apply { showItems(isEmpty = false) }
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                onMove = { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } },
            ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(50.dp).clickable { clicks++ }) }
        }
    }

    @Test fun `long press and drag moves a row down`() {
        start()
        drag("Row 2", 2f)
        rule.waitForIdle()
        assertEquals(listOf(1, 3, 4, 2, 5), items)
        assertEquals(150f, rule.onNodeWithText("Row 2").getUnclippedBoundsInRoot().top.value, 0.5f)
        assertEquals(0, clicks)
    }

    @Test fun `drag can reach the first place`() {
        start()
        drag("Row 4", -3.2f)
        rule.waitForIdle()
        assertEquals(listOf(4, 1, 2, 3, 5), items)
        assertEquals(0f, rule.onNodeWithText("Row 4").getUnclippedBoundsInRoot().top.value, 0.5f)
    }

    private fun startWith(
        rows: List<Int>,
        isHeader: ((Int) -> Boolean)? = null,
        state: LazyListState = LazyListState(),
        onMove: (Int, Int) -> Unit,
    ) {
        items = rows
        val controller = SuperListController().apply { showItems(isEmpty = false) }
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                listState = state,
                isStickyHeader = isHeader,
                onMove = onMove,
            ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(50.dp)) }
        }
        rule.waitForIdle()
    }

    private fun move(from: Int, to: Int) {
        items = items.toMutableList().apply { add(to, removeAt(from)) }
    }

    @Test fun `indexes are those of the given list when a row repeats`() {
        startWith(listOf(1, 2, 1, 3, 4)) { from, to -> move(from, to) }
        drag("Row 3", 1f)
        rule.waitForIdle()
        assertEquals(listOf(1, 2, 1, 4, 3), items)
    }

    @Test fun `a refused move does not stop the drag`() {
        startWith((1..5).toList()) { from, to -> if (to != 2) move(from, to) }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Row 2").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(Offset(0f, height / 10f)) }
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Row 2").performTouchInput {
            repeat(10) { moveBy(Offset(0f, height / 10f)) }
            up()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(listOf(1, 3, 4, 2, 5), items)
    }

    @Test fun `a row never jumps above the pinned header`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        startWith((0..40).toList(), isHeader = { it == 10 }, state = LazyListState(14, 0)) { from, to ->
            moves += from to to
            move(from, to)
        }
        drag("Row 16", -2f)
        rule.waitForIdle()
        assertTrue("moves $moves", moves.isNotEmpty() && moves.all { it.second > 10 })
    }

    @Test fun `sticky headers stay in place`() {
        startWith((0..10).toList(), isHeader = { it == 2 }) { from, to -> move(from, to) }
        drag("Row 2", 2f)
        rule.waitForIdle()
        assertEquals((0..10).toList(), items)
    }
}
