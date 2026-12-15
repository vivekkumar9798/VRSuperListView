package io.github.vivekkumar9798.superlist.paging

import io.github.vivekkumar9798.superlist.model.Edge
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadMoreTriggerTest {
    private val bottom = LoadMoreTrigger(Edge.BOTTOM, threshold = 10)

    @Test fun `bottom fires at the threshold`() {
        assertFalse(bottom.shouldLoad(0, 8, 20, 1))
        assertTrue(bottom.shouldLoad(0, 9, 20, 1))
    }

    @Test fun `page shorter than the screen fires`() = assertTrue(bottom.shouldLoad(0, 4, 5, 1))

    @Test fun `empty list never fires`() = assertFalse(bottom.shouldLoad(-1, -1, 0, 1))

    @Test fun `nothing laid out yet never fires`() = assertFalse(bottom.shouldLoad(-1, -1, 5, 1))

    @Test fun `waits for rows or a refresh after firing`() {
        bottom.onFired(20, 1)
        assertFalse(bottom.shouldLoad(0, 19, 20, 1))
        assertTrue(bottom.shouldLoad(0, 29, 30, 1))
        assertTrue(bottom.shouldLoad(0, 19, 20, 2))
    }

    @Test fun `top fires at the threshold`() {
        val top = LoadMoreTrigger(Edge.TOP, threshold = 10)
        assertTrue(top.shouldLoad(10, 20, 50, 1))
        assertFalse(top.shouldLoad(11, 20, 50, 1))
    }

    @Test fun `loads three screens ahead by default`() {
        val default = LoadMoreTrigger(Edge.BOTTOM)
        assertTrue(default.shouldLoad(0, 9, 40, 1))
        assertFalse(default.shouldLoad(0, 9, 41, 1))
    }
}
