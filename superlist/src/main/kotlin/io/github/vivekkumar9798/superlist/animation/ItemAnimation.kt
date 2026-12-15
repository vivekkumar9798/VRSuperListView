package io.github.vivekkumar9798.superlist.animation

public enum class ItemAnimation(
    public val startAlpha: Float,
    public val offsetXDp: Float = 0f,
    public val offsetYDp: Float = 0f,
    public val startScale: Float = 1f,
    public val startRotationX: Float = 0f,
    public val overshoots: Boolean = false,
) {
    NONE(startAlpha = 1f),
    FADE(startAlpha = 0f),
    SLIDE_UP(startAlpha = 0f, offsetYDp = 56f),
    SLIDE_SIDE(startAlpha = 0f, offsetXDp = 96f),
    POP(startAlpha = 0f, startScale = 0.8f, overshoots = true),
    FLIP(startAlpha = 0f, offsetYDp = 24f, startRotationX = -50f),
    ;

    public fun offsetXDp(position: Int): Float = if (position % 2 == 0) -offsetXDp else offsetXDp

    public companion object {
        public const val DURATION_MILLIS: Int = 320
        public const val STAGGER_MILLIS: Int = 45
        public const val MAX_STAGGERED: Int = 10
        public const val OVERSHOOT_TENSION: Float = 1.6f
    }
}
