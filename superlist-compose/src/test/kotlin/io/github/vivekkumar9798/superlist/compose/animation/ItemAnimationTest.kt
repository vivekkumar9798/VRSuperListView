package io.github.vivekkumar9798.superlist.compose.animation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ItemAnimationTest {
    @get:Rule val rule = createComposeRule()
    private val controller = SuperListController()
    private val listState = LazyListState()

    private fun top(row: Int) = rule.onNodeWithText("Row $row").getUnclippedBoundsInRoot().top.value

    private fun show(animation: ItemAnimation) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            VRSuperList(
                items = (0..49).toList(),
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                listState = listState,
                itemAnimation = animation,
            ) { _, item -> Text("Row $item", Modifier.fillMaxWidth().height(50.dp)) }
        }
        controller.showItems(isEmpty = false)
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
    }

    private fun scrollTo(index: Int) {
        rule.runOnUiThread { runBlocking { listState.scrollToItem(index) } }
        repeat(2) { rule.mainClock.advanceTimeByFrame() }
    }

    @Test fun `rows slide in once`() {
        show(ItemAnimation.SLIDE_UP)
        assertTrue(top(0) > 1f)
        rule.mainClock.advanceTimeBy(3_000)
        assertEquals(0f, top(0), 0.5f)
        scrollTo(20)
        assertTrue(top(20) > 1f)
        rule.mainClock.advanceTimeBy(3_000)
        scrollTo(0)
        assertEquals(0f, top(0), 0.5f)
    }

    @Test fun `none leaves rows in place`() {
        show(ItemAnimation.NONE)
        assertEquals(0f, top(0), 0.5f)
    }
}
