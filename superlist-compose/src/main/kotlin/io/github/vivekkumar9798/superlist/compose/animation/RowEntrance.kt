package io.github.vivekkumar9798.superlist.compose.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import kotlinx.coroutines.flow.first

internal class RowEntrance {
    private val seen = HashSet<Any>()
    private var batchFrame = 0L
    private var startedInBatch = 0

    fun reset() = seen.clear()

    fun isNew(key: Any): Boolean = key !in seen

    fun start(key: Any, frame: Long, scrolling: Boolean): Int {
        seen += key
        if (frame != batchFrame) {
            batchFrame = frame
            startedInBatch = 0
        }
        val order = if (scrolling) 0 else startedInBatch.coerceAtMost(ItemAnimation.MAX_STAGGERED)
        startedInBatch++
        return order * ItemAnimation.STAGGER_MILLIS
    }
}

private val Overshoot = Easing { fraction ->
    val t = fraction - 1f
    t * t * ((ItemAnimation.OVERSHOOT_TENSION + 1f) * t + ItemAnimation.OVERSHOOT_TENSION) + 1f
}

@Composable
internal fun Modifier.rowEntrance(
    animation: ItemAnimation,
    entrance: RowEntrance,
    key: Any,
    position: Int,
    isScrolling: () -> Boolean,
): Modifier {
    val progress = remember(key) { Animatable(if (entrance.isNew(key)) 0f else 1f) }
    var placed by remember(key) { mutableStateOf(false) }

    LaunchedEffect(key) {
        if (progress.value == 1f) return@LaunchedEffect
        snapshotFlow { placed }.first { it }
        val delay = withFrameNanos { frame -> entrance.start(key, frame, isScrolling()) }
        val easing = if (animation.overshoots) Overshoot else LinearOutSlowInEasing
        progress.animateTo(1f, tween(ItemAnimation.DURATION_MILLIS, delay, easing))
    }

    return onPlaced { placed = true }.graphicsLayer {
        val done = progress.value
        if (done == 1f) return@graphicsLayer
        val left = 1f - done
        alpha = (animation.startAlpha + (1f - animation.startAlpha) * done).coerceIn(0f, 1f)
        translationX = animation.offsetXDp(position).dp.toPx() * left
        translationY = animation.offsetYDp.dp.toPx() * left
        scaleX = 1f - (1f - animation.startScale) * left
        scaleY = scaleX
        rotationX = animation.startRotationX * left
    }
}
