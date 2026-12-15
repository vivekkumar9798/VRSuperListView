package io.github.vivekkumar9798.superlist.sample.ui.list

import androidx.annotation.ColorRes
import io.github.vivekkumar9798.superlist.sample.R

enum class CardLook(
    @param:ColorRes val background: Int,
    @param:ColorRes val title: Int,
    @param:ColorRes val stroke: Int,
    val cornerDp: Float,
    val elevationDp: Float,
    val serif: Boolean,
) {
    SHADOW(R.color.card, R.color.card_title, 0, cornerDp = 20f, elevationDp = 4f, serif = false),
    OUTLINE(R.color.card, R.color.brand, R.color.brand, cornerDp = 8f, elevationDp = 0f, serif = false),
    TINTED(R.color.card_tinted, R.color.card_title, 0, cornerDp = 28f, elevationDp = 0f, serif = true),
    ;

    fun next(): CardLook = entries[(ordinal + 1) % entries.size]
}
