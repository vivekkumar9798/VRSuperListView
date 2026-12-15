package io.github.vivekkumar9798.superlist.compose.expansion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.VRExpandableList
import io.github.vivekkumar9798.superlist.controller.SuperListController
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VRExpandableListTest {
    @get:Rule val rule = createComposeRule()

    private val groups = listOf(1 to listOf("a", "b"), 2 to listOf("c"))
    private val controller = SuperListController().apply { showItems(isEmpty = false) }

    private fun start(single: Boolean): StateRestorationTester {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            VRExpandableList(
                groups = groups,
                groupKey = { it.first },
                childrenOf = { it.second },
                childKey = { it },
                expansion = rememberExpansionState(singleExpand = single),
                controller = controller,
                groupContent = { group, expanded, toggle ->
                    Text("${group.first}:$expanded", Modifier.height(40.dp).clickable(onClick = toggle))
                },
                childContent = { _, child -> Text(child, Modifier.height(40.dp)) },
            )
        }
        return tester
    }

    @Test fun `group opens closes and survives recreation`() {
        val tester = start(single = false)
        rule.onNodeWithText("a").assertDoesNotExist()
        rule.onNodeWithText("1:false").performClick()
        rule.onNodeWithText("a").assertIsDisplayed()
        tester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("b").assertIsDisplayed()
        rule.onNodeWithText("1:true").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("a").assertDoesNotExist()
    }

    @Test fun `single mode keeps one group open`() {
        start(single = true)
        rule.onNodeWithText("1:false").performClick()
        rule.onNodeWithText("2:false").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("a").assertDoesNotExist()
        rule.onNodeWithText("c").assertIsDisplayed()
    }
}
