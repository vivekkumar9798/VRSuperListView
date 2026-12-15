package io.github.vivekkumar9798.superlist.compose.paging

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.Edge
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PagingGapsTest {
    @get:Rule val rule = createComposeRule()

    private val controller = SuperListController().apply { showItems(isEmpty = false) }
    private var items by mutableStateOf((1..10).toList())
    private var loads = 0

    private fun start() {
        rule.setContent {
            VRSuperList(
                items = items,
                key = { it },
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                onLoadMoreBottom = { loads++ },
            ) { _, item -> Text("Row $item", Modifier.height(50.dp)) }
        }
        rule.waitForIdle()
        assertEquals(1, loads)
    }

    @Test fun `an empty page with more to come loads the next one`() {
        start()
        controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = 0, endReached = false)
        rule.waitForIdle()
        assertEquals(2, loads)
    }

    @Test fun `a page of known rows loads the next one`() {
        start()
        rule.runOnIdle {
            items = items + items
            controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = 10)
        }
        rule.waitForIdle()
        assertEquals(2, loads)
    }
}
