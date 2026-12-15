package io.github.vivekkumar9798.superlist.compose

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.controller.SuperListController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VRSuperGridTest {
    @get:Rule val rule = createComposeRule()

    @Test fun `grid shows footer across all columns`() {
        val controller = SuperListController()
        val gridState = LazyGridState()
        var calls = 0
        rule.setContent {
            VRSuperGrid(
                items = (1..9).toList() + 9,
                key = { it },
                columns = GridCells.Fixed(3),
                modifier = Modifier.size(300.dp, 400.dp),
                controller = controller,
                gridState = gridState,
                onLoadMoreBottom = { calls++ },
            ) { _, item -> Text("Cell $item", Modifier.height(50.dp)) }
        }
        controller.showItems(isEmpty = false)
        rule.waitForIdle()
        assertEquals(1, calls)
        val info = gridState.layoutInfo
        assertEquals(10, info.totalItemsCount)
        assertEquals(info.viewportSize.width, info.visibleItemsInfo.last().size.width)
        assertEquals(2, info.visibleItemsInfo[2].column)
    }
}
