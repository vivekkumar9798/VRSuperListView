package io.github.vivekkumar9798.superlist.compose.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.compose.VRSuperRow
import io.github.vivekkumar9798.superlist.compose.VRSuperStaggeredGrid
import io.github.vivekkumar9798.superlist.controller.SuperListController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LayoutTypesTest {
    @get:Rule val rule = createComposeRule()

    private val controller = SuperListController().apply { showItems(isEmpty = false) }
    private var loads = 0

    @Test fun `row is horizontal and loads more at the end`() {
        val state = LazyListState()
        rule.setContent {
            VRSuperRow(
                items = (1..100).toList(),
                key = { it },
                modifier = Modifier.size(300.dp, 80.dp),
                controller = controller,
                listState = state,
                snap = true,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                onLoadMoreEnd = { loads++ },
            ) { _, item -> Text("Row $item", Modifier.size(100.dp, 40.dp)) }
        }
        val first = rule.onNodeWithText("Row 1").getUnclippedBoundsInRoot()
        val second = rule.onNodeWithText("Row 2").getUnclippedBoundsInRoot()
        assertEquals(first.top.value, second.top.value, 0.5f)
        assertEquals(110f, second.left.value, 0.5f)
        assertEquals(0, loads)
        rule.runOnIdle { runBlocking { state.scrollToItem(80) } }
        rule.waitForIdle()
        assertEquals(1, loads)
    }

    @Test fun `staggered grid packs uneven rows and loads more`() {
        val state = LazyStaggeredGridState()
        rule.setContent {
            VRSuperStaggeredGrid(
                items = (1..100).toList(),
                key = { it },
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                gridState = state,
                onLoadMoreBottom = { loads++ },
            ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(if (item % 2 == 1) 40.dp else 90.dp)) }
        }
        assertEquals(40f, rule.onNodeWithText("Row 3").getUnclippedBoundsInRoot().top.value, 0.5f)
        assertEquals(0, loads)
        rule.runOnIdle { runBlocking { state.scrollToItem(80) } }
        rule.waitForIdle()
        assertEquals(1, loads)
    }

    @Test fun `sticky header stays at the top`() {
        val state = LazyListState()
        rule.setContent {
            VRSuperList(
                items = (0..99).toList(),
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                listState = state,
                isStickyHeader = { it % 10 == 0 },
            ) { _, item -> Text("Row $item", Modifier.height(40.dp)) }
        }
        rule.runOnIdle { runBlocking { state.scrollToItem(14) } }
        rule.onNodeWithText("Row 10").assertIsDisplayed()
        assertEquals(0f, rule.onNodeWithText("Row 10").getUnclippedBoundsInRoot().top.value, 0.5f)
    }

    @Test fun `chat stays at the newest message when the keyboard takes space`() {
        var height: Dp by mutableStateOf(400.dp)
        val state = LazyListState()
        rule.setContent {
            VRSuperList(
                items = (1..50).toList(),
                key = { it },
                modifier = Modifier.size(300.dp, height),
                controller = controller,
                listState = state,
                stackFromEnd = true,
            ) { _, item -> Text("Row $item", Modifier.height(40.dp)) }
        }
        rule.onNodeWithText("Row 50").assertIsDisplayed()
        height = 300.dp
        rule.waitForIdle()
        height = 200.dp
        rule.onNodeWithText("Row 50").assertIsDisplayed()
        height = 400.dp
        rule.onNodeWithText("Row 50").assertIsDisplayed()
        rule.runOnIdle { assertTrue(!state.canScrollForward) }
    }
}
