package io.github.vivekkumar9798.superlist.paging

import io.github.vivekkumar9798.superlist.model.Edge

public class LoadMoreTrigger(public val edge: Edge, public var threshold: Int = DEFAULT_THRESHOLD) {
    private var firedTotal = -1
    private var firedGeneration = -1

    public fun shouldLoad(firstVisible: Int, lastVisible: Int, total: Int, generation: Int): Boolean {
        if (total == 0 || firstVisible < 0 || lastVisible < 0) return false
        if (total == firedTotal && generation == firedGeneration) return false
        val unseen = when (edge) {
            Edge.TOP -> firstVisible
            Edge.BOTTOM -> total - 1 - lastVisible
        }
        return unseen <= threshold
    }

    public fun onFired(total: Int, generation: Int) {
        firedTotal = total
        firedGeneration = generation
    }

    public companion object {
        public const val DEFAULT_THRESHOLD: Int = 30
    }
}
