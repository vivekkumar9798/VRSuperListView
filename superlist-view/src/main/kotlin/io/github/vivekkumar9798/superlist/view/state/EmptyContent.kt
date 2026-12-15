package io.github.vivekkumar9798.superlist.view.state

import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import io.github.vivekkumar9798.superlist.view.R

internal data class EmptyContent(
    val title: CharSequence? = null,
    val message: CharSequence? = null,
    val icon: Drawable? = null,
    val buttonText: CharSequence? = null,
    val onButtonClick: (() -> Unit)? = null,
    val textColor: Int? = null,
    val font: Typeface? = null,
) {

    fun bindTo(view: View, previous: EmptyContent?) {
        val titleView = view.findViewById<TextView>(R.id.vrsl_empty_title)
        val messageView = view.findViewById<TextView>(R.id.vrsl_empty_message)
        title?.let { titleView?.text = it }
        if (message != previous?.message) messageView?.showText(message)
        if (icon !== previous?.icon) {
            view.findViewById<ImageView>(R.id.vrsl_empty_icon)?.let {
                it.setImageDrawable(icon)
                it.isVisible = icon != null
            }
        }
        if (buttonText != previous?.buttonText || onButtonClick !== previous?.onButtonClick) {
            view.findViewById<TextView>(R.id.vrsl_empty_button)?.let { button ->
                button.showText(buttonText)
                button.setOnClickListener { onButtonClick?.invoke() }
            }
        }
        listOfNotNull(titleView, messageView).forEach { text ->
            textColor?.let(text::setTextColor)
            font?.let { text.typeface = Typeface.create(it, text.typeface?.style ?: Typeface.NORMAL) }
        }
    }

    private fun TextView.showText(value: CharSequence?) {
        text = value
        isVisible = value != null
    }
}
