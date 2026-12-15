package io.github.vivekkumar9798.superlist.compose.style

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.style.DividerVisibility
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SuperListCardTest {
    @get:Rule val rule = createComposeRule()

    @Test fun `card passes its text look to the content`() {
        var color = Color.Unspecified
        var font: FontFamily? = null
        var size = 0.sp
        rule.setContent {
            SuperListCard(
                style = SuperListCardStyle(
                    contentColor = Color.Blue,
                    fontFamily = FontFamily.Serif,
                    fontSize = 21.sp,
                ),
            ) {
                color = LocalContentColor.current
                font = LocalTextStyle.current.fontFamily
                size = LocalTextStyle.current.fontSize
                Text("Hello")
            }
        }
        rule.waitForIdle()
        assertEquals(Color.Blue, color)
        assertEquals(FontFamily.Serif, font)
        assertEquals(21.sp, size)
    }

    @Test fun `card font reaches themed text styles`() {
        var font: FontFamily? = null
        rule.setContent {
            SuperListCard(style = SuperListCardStyle(fontFamily = FontFamily.Serif)) {
                font = MaterialTheme.typography.titleMedium.fontFamily
            }
        }
        rule.waitForIdle()
        assertEquals(FontFamily.Serif, font)
    }

    @Test fun `divider can be hidden with space or gone`() {
        var visibility by mutableStateOf(DividerVisibility.VISIBLE)
        val controller = SuperListController().apply { showItems(isEmpty = false) }
        rule.setContent {
            VRSuperList(
                items = listOf(1, 2),
                key = { it },
                modifier = Modifier.size(300.dp),
                controller = controller,
                dividerVisibility = visibility,
                divider = { Text("line", Modifier.width(50.dp).height(10.dp).testTag("line")) },
            ) { _, item -> Text("Row $item", Modifier.height(40.dp)) }
        }
        fun secondTop(): Dp = rule.onNodeWithText("Row 2").getUnclippedBoundsInRoot().top
        assertEquals(50f, secondTop().value, 0.5f)
        visibility = DividerVisibility.INVISIBLE
        assertEquals(50f, secondTop().value, 0.5f)
        rule.onNodeWithTag("line").assertDoesNotExist()
        visibility = DividerVisibility.GONE
        assertEquals(40f, secondTop().value, 0.5f)
    }
}
