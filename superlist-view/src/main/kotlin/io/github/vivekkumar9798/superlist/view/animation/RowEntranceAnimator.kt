package io.github.vivekkumar9798.superlist.view.animation

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.view.R

internal class RowEntranceAnimator {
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

        val current = animation
        val offsetX = current.offsetXDp(position) * density
        val offsetY = current.offsetYDp * density
        finish(row)
        place(row, current, offsetX, offsetY, alphaDone = 0f, moveDone = 0f)
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.startDelay = order * ItemAnimation.STAGGER_MILLIS.toLong()
        animator.duration = ItemAnimation.DURATION_MILLIS.toLong()
        animator.interpolator = null
        animator.addUpdateListener {
            val time = it.animatedFraction
            val curve = if (current.overshoots) overshoot else slowDown
            place(row, current, offsetX, offsetY, slowDown.getInterpolation(time), curve.getInterpolation(time))
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                row.setTag(R.id.vrsl_entering, null)
                place(row, current, offsetX, offsetY, alphaDone = 1f, moveDone = 1f)
            }
        })
        row.setTag(R.id.vrsl_entering, animator)
        animator.start()
    }

    fun finish(row: View) {
        (row.getTag(R.id.vrsl_entering) as? ValueAnimator)?.end()
    }

    fun isEntering(row: View): Boolean = row.getTag(R.id.vrsl_entering) != null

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

    private fun place(
        row: View,
        animation: ItemAnimation,
        offsetX: Float,
        offsetY: Float,
        alphaDone: Float,
        moveDone: Float,
    ) {
        val left = 1f - moveDone
        row.alpha = animation.startAlpha + (1f - animation.startAlpha) * alphaDone
        row.translationZ = row.elevation * (row.alpha - 1f)
        row.translationX = offsetX * left
        row.translationY = offsetY * left
        row.scaleX = 1f - (1f - animation.startScale) * left
        row.scaleY = row.scaleX
        row.rotationX = animation.startRotationX * left
    }
}
