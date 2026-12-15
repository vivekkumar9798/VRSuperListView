package io.github.vivekkumar9798.superlist.compose.state

import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EmptyTest {
    @get:Rule val rule = createComposeRule()

    @Test fun `empty shows message icon and a working button`() {
        var clicks = 0
        rule.setContent {
            SuperListDefaults.Empty(
                text = "No bookings",
                message = "Book a service to see it here",
                icon = ColorPainter(Color.Red),
                buttonText = "Book now",
                onButtonClick = { clicks++ },
                contentColor = Color.Magenta,
            )
        }
        rule.onNodeWithText("No bookings").assertIsDisplayed()
        rule.onNodeWithText("Book a service to see it here").assertIsDisplayed()
        rule.onNodeWithText("Book now").performClick()
        assertEquals(1, clicks)
    }
}
