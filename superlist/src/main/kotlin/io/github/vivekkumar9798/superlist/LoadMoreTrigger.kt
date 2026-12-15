package io.github.vivekkumar9798.superlist

/**
 * Decides when one [edge] is close enough to load more. Not thread-safe: use it from the UI thread.
 *
 * After firing it waits until the number of items changes or a refresh finishes, so a load
 * whose rows are not on screen yet, or that added none, cannot fire again in a loop.
 *
 * @property threshold fire when this many items or fewer are still unseen at the edge.
 */
public class LoadMoreTrigger(public val edge: Edge, public var threshold: Int = DEFAULT_THRESHOLD) {
    private var firedTotal = -1
    private var firedGeneration = -1

    /** True if the edge should load, given the visible item positions and the [total] item count. */
    public fun shouldLoad(firstVisible: Int, lastVisible: Int, total: Int, generation: Int): Boolean {
        if (total == 0 || firstVisible < 0 || lastVisible < 0) return false
        if (total == firedTotal && generation == firedGeneration) return false
        val unseen = when (edge) {
            Edge.TOP -> firstVisible
            Edge.BOTTOM -> total - 1 - lastVisible
        }
        return unseen <= threshold
    }

    /** Records that a load started. */
    public fun onFired(total: Int, generation: Int) {
        firedTotal = total
        firedGeneration = generation
    }

    public companion object {
        /** The default [threshold]. */
        public const val DEFAULT_THRESHOLD: Int = 10
    }
}
