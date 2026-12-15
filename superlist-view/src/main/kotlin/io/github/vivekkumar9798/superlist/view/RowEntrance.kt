package io.github.vivekkumar9798.superlist.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import io.github.vivekkumar9798.superlist.ItemAnimation

internal class RowEntrance {
    var animation: ItemAnimation = ItemAnimation.NONE
    private var firstSeen = -1
    private var lastSeen = -1
    private var startedInPass = 0

    private val slowDown = DecelerateInterpolator(1.5f)
    private val overshoot = OvershootInterpolator(ItemAnimation.OVERSHOOT_TENSION)

    fun reset() {
        firstSeen = -1
        lastSeen = -1
    }

    fun onPassFinished() {
        startedInPass = 0
    }

    fun onInserted(position: Int, count: Int) {
        if (lastSeen < 0 || position > lastSeen) return
        if (position <= firstSeen) firstSeen += count
        lastSeen += count
    }

    fun onRemoved(position: Int, count: Int) {
        if (lastSeen < 0 || position > lastSeen) return
        if (position < firstSeen) firstSeen = (firstSeen - count).coerceAtLeast(0)
        lastSeen = (lastSeen - count).coerceAtLeast(-1)
        if (lastSeen < firstSeen) reset()
    }

    fun onAttached(row: View, position: Int, scrolling: Boolean) {
        if (!markSeen(position) || animation == ItemAnimation.NONE) return
        val density = row.resources.displayMetrics.density
        val order = if (scrolling) 0 else startedInPass.coerceAtMost(ItemAnimation.MAX_STAGGERED)
        startedInPass++

        row.alpha = animation.startAlpha
        row.translationX = animation.offsetXDp(position) * density
        row.translationY = animation.offsetYDp * density
        row.scaleX = animation.startScale
        row.scaleY = animation.startScale
        row.rotationX = animation.startRotationX
        row.animate()
            .alpha(1f).translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).rotationX(0f)
            .setStartDelay(order * ItemAnimation.STAGGER_MILLIS.toLong())
            .setDuration(ItemAnimation.DURATION_MILLIS.toLong())
            .setInterpolator(if (animation.overshoots) overshoot else slowDown)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animator: Animator) = settle(row)
                override fun onAnimationEnd(animator: Animator) = release(row)
            })
        row.setTag(R.id.vrsl_entering, true)
    }

    fun onDetached(row: View) {
        if (row.getTag(R.id.vrsl_entering) != true) return
        row.animate().cancel()
        settle(row)
        release(row)
    }

    private fun markSeen(position: Int): Boolean {
        if (position < 0) return false
        if (lastSeen < 0) {
            firstSeen = position
            lastSeen = position
            return true
        }
        if (position in firstSeen..lastSeen) return false
        firstSeen = minOf(firstSeen, position)
        lastSeen = maxOf(lastSeen, position)
        return true
    }

    private fun settle(row: View) {
        row.alpha = 1f
        row.translationX = 0f
        row.translationY = 0f
        row.scaleX = 1f
        row.scaleY = 1f
        row.rotationX = 0f
    }

    private fun release(row: View) {
        row.setTag(R.id.vrsl_entering, null)
        row.animate().setListener(null).setStartDelay(0).interpolator = null
    }
}
