package io.github.vivekkumar9798.superlist.expansion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpansionStateTest {
    @Test fun `toggle opens and closes`() {
        val state = ExpansionState()
        state.toggle(1)
        assertTrue(state.isExpanded(1))
        state.toggle(1)
        assertFalse(state.isExpanded(1))
    }

    @Test fun `many groups stay open by default`() {
        val state = ExpansionState(initiallyExpanded = setOf(1))
        state.expand(2)
        assertEquals(setOf(1, 2), state.expandedIds.value)
        state.collapse(1)
        assertEquals(setOf(2), state.expandedIds.value)
    }

    @Test fun `single mode closes the other group`() {
        val state = ExpansionState(singleExpand = true)
        state.toggle(1)
        state.toggle(2)
        assertEquals(setOf(2), state.expandedIds.value)
        state.expandAll(listOf(5, 6))
        assertEquals(setOf(5), state.expandedIds.value)
    }

    @Test fun `all groups can be opened and closed`() {
        val state = ExpansionState()
        state.expandAll(listOf(1, 2, 3))
        assertEquals(setOf(1, 2, 3), state.expandedIds.value)
        state.collapseAll()
        assertEquals(emptySet<Any>(), state.expandedIds.value)
    }
}
