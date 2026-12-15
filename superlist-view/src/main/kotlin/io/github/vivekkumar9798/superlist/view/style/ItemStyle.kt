package io.github.vivekkumar9798.superlist.view.style

import android.graphics.Typeface
import androidx.annotation.ColorInt

public data class ItemStyle(
    @param:ColorInt val backgroundColor: Int? = null,
    val cornerRadiusDp: Float? = null,
    @param:ColorInt val strokeColor: Int? = null,
    val strokeWidthDp: Float = 0f,
    val elevationDp: Float? = null,
    @param:ColorInt val shadowColor: Int? = null,
    val text: ItemTextStyle = ItemTextStyle(),
    val textById: Map<Int, ItemTextStyle> = emptyMap(),
)

public data class ItemTextStyle(
    @param:ColorInt val color: Int? = null,
    val font: Typeface? = null,
    val sizeSp: Float? = null,
)
