package io.github.vivekkumar9798.superlist.view.style

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import io.github.vivekkumar9798.superlist.view.R
import kotlin.math.roundToInt

private class StyledBackground(val style: ItemStyle, val drawable: Drawable)

internal class ItemStyler(private val density: Float) {

    var style: ItemStyle = ItemStyle()

    fun apply(row: View) {
        applyCard(row)
        if (style.text != ItemTextStyle() || style.textById.isNotEmpty()) applyText(row)
    }

    private fun applyCard(row: View) {
        val hasShape = style.backgroundColor != null || style.cornerRadiusDp != null || style.strokeColor != null
        val current = row.getTag(R.id.vrsl_styled) as? StyledBackground
        val isStyled = current != null && current.style == style && current.drawable === row.background
        if (hasShape && !isStyled) {
            val shape = GradientDrawable().apply {
                color = style.backgroundColor?.let(ColorStateList::valueOf) ?: row.ownColor()
                cornerRadius = (style.cornerRadiusDp ?: 0f) * density
                style.strokeColor?.let { setStroke((style.strokeWidthDp * density).roundToInt(), it) }
            }
            row.background = shape
            row.setTag(R.id.vrsl_styled, StyledBackground(style, shape))
            row.clipToOutline = true
        }
        if (style.backgroundColor != null && row.backgroundTintList != null) row.backgroundTintList = null
        style.elevationDp?.let { row.elevation = it * density }
        val shadow = style.shadowColor
        if (shadow != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            row.outlineAmbientShadowColor = shadow
            row.outlineSpotShadowColor = shadow
        }
    }

    private fun View.ownColor(): ColorStateList = when (val own = background) {
        is GradientDrawable -> own.color
        is ColorDrawable -> ColorStateList.valueOf(own.color)
        else -> null
    } ?: ColorStateList.valueOf(Color.TRANSPARENT)

    private fun applyText(view: View) {
        if (view is TextView) {
            applyText(view, style.text)
            style.textById[view.id]?.let { applyText(view, it) }
        }
        if (view is ViewGroup) view.children.forEach(::applyText)
    }

    private fun applyText(view: TextView, text: ItemTextStyle) {
        text.color?.let(view::setTextColor)
        text.sizeSp?.let { view.setTextSize(TypedValue.COMPLEX_UNIT_SP, it) }
        text.font?.let { view.typeface = Typeface.create(it, view.typeface?.style ?: Typeface.NORMAL) }
    }
}
