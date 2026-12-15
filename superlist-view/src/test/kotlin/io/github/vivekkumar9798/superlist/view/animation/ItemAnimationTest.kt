package io.github.vivekkumar9798.superlist.view.animation

import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.view.R
import io.github.vivekkumar9798.superlist.view.VRSuperListView
import io.github.vivekkumar9798.superlist.view.idle
import io.github.vivekkumar9798.superlist.view.jumpTo
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rowAt
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowChoreographer

@RunWith(RobolectricTestRunner::class)
class ItemAnimationTest {
    init {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
    }

    private val activity = newActivity()
    private val adapter = rowAdapter()

    private fun list(animation: String?, stackFromEnd: Boolean = false): VRSuperListView {
        val attrs = Robolectric.buildAttributeSet()
            .addAttribute(R.attr.vrsl_stackFromEnd, stackFromEnd.toString())
            .apply { if (animation != null) addAttribute(R.attr.vrsl_itemAnimation, animation) }.build()
        return VRSuperListView(activity, attrs).also {
            it.setAdapter(adapter)
            activity.setContentView(it)
            idle()
        }
    }

    private fun VRSuperListView.show(range: IntRange) {
        adapter.submitAndWait(rows(range))
        controller.showItems(isEmpty = false)
        idle()
    }

    private fun finishAnimations() = repeat(60) { idle() }

    private fun VRSuperListView.alpha(position: Int) = recyclerView.rowAt(position).alpha

    @Test fun `rows do not animate by default`() {
        val list = list(animation = null)
        list.show(1..50)
        assertEquals(ItemAnimation.NONE, list.itemAnimation)
        assertEquals(1f, list.alpha(0))
    }

    @Test fun `each row animates once`() {
        val list = list("fade")
        list.show(1..50)
        assertTrue(list.alpha(0) < 1f)
        finishAnimations()
        assertEquals(1f, list.alpha(0))
        list.recyclerView.jumpTo(40)
        assertTrue(list.alpha(40) < 1f)
        finishAnimations()
        list.recyclerView.jumpTo(0)
        assertEquals(1f, list.alpha(0))
    }

    @Test fun `every animation ends at rest`() {
        val list = list("fade")
        for (animation in ItemAnimation.entries) {
            list.controller.showLoading(); idle()
            list.itemAnimation = animation
            list.show(1..50)
            finishAnimations()
            val row = list.recyclerView.rowAt(1)
            assertEquals(
                animation.name,
                listOf(1f, 0f, 0f, 1f, 1f, 0f),
                listOf(row.alpha, row.translationX, row.translationY, row.scaleX, row.scaleY, row.rotationX),
            )
        }
    }

    @Test fun `seen rows stay still after a prepend`() {
        val list = list("slideUp", stackFromEnd = true)
        list.show(101..150)
        finishAnimations()
        adapter.submitAndWait(rows(81..150)); idle()
        assertEquals(1f, list.alpha(69))
        list.recyclerView.jumpTo(10)
        assertTrue(list.alpha(10) < 1f)
    }

    @Test fun `row leaving early is reset for reuse`() {
        val list = list("pop")
        list.show(1..50)
        val row = list.recyclerView.rowAt(0)
        list.recyclerView.jumpTo(40)
        assertTrue(row.parent == null || row.alpha < 1f)
        if (row.parent == null) assertEquals(listOf(1f, 1f), listOf(row.alpha, row.scaleX))
    }
}
