package io.github.vivekkumar9798.superlist.view.header

import android.util.SparseArray
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import io.github.vivekkumar9798.superlist.view.style.ItemStyler

internal class StickyHeaderPresenter(
    private val list: RecyclerView,
    private val container: ViewGroup,
    private val styler: ItemStyler,
    private val onClick: (Int) -> Unit,
) : RecyclerView.SimpleOnItemTouchListener() {

    var isHeader: ((Int) -> Boolean)? = null
    var adapter: RecyclerView.Adapter<*>? = null
        set(value) {
            hide()
            holders.clear()
            invalidate()
            field = value
        }

    private val holders = SparseArray<RecyclerView.ViewHolder>()
    private var shown: RecyclerView.ViewHolder? = null
    private var shownPosition = RecyclerView.NO_POSITION
    private var stale = false
    private var knownFirst = RecyclerView.NO_POSITION
    private var knownHeader = RecyclerView.NO_POSITION
    private var stoppedFling = false

    var isTouched = false
        private set

    val view: View? get() = shown?.itemView

    private val taps = GestureDetector(
        list.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val inside = isInside(e)
                if (inside && !stoppedFling) onClick(shownPosition)
                return inside
            }
        },
    )

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            isTouched = isInside(e)
            stoppedFling = rv.scrollState == RecyclerView.SCROLL_STATE_SETTLING
        }
        return isHeader != null && taps.onTouchEvent(e)
    }

    private fun isInside(e: MotionEvent): Boolean {
        val header = view ?: return false
        return e.y <= header.translationY + header.height && e.x >= header.left && e.x <= header.right
    }

    fun invalidate() {
        stale = true
        knownFirst = RecyclerView.NO_POSITION
    }

    fun recreate() {
        hide()
        holders.clear()
    }

    fun update() {
        val headers = isHeader ?: return hide()
        val count = adapter?.itemCount ?: 0
        val line = if (list.clipToPadding) list.paddingTop else 0
        val first = list.children
            .filter { it.bottom > line }
            .map(list::getChildAdapterPosition)
            .filter { it in 0 until count }
            .minOrNull() ?: return hide()
        val position = headerAbove(first, headers)
        if (position == RecyclerView.NO_POSITION) return hide()
        val own = list.findViewHolderForAdapterPosition(position)?.itemView
        if (own != null && own.top >= line) return hide()

        val header = show(position)
        val next = list.children
            .filter { list.getChildAdapterPosition(it).let { row -> row in position + 1 until count && headers(row) } }
            .minOfOrNull { it.top }
        header.translationY = minOf(line, (next ?: Int.MAX_VALUE) - header.measuredHeight).toFloat()
    }

    private fun headerAbove(first: Int, headers: (Int) -> Boolean): Int {
        val known = knownFirst != RecyclerView.NO_POSITION
        val stillBelowHeader = known && first < knownFirst && knownHeader <= first
        if (!stillBelowHeader) {
            val unknown = if (known && first >= knownFirst) first downTo knownFirst + 1 else first downTo 0
            val found = unknown.firstOrNull(headers)
            knownHeader = found ?: if (known && first >= knownFirst) knownHeader else RecyclerView.NO_POSITION
        }
        knownFirst = first
        return knownHeader
    }

    private fun show(position: Int): View {
        val current = shown
        if (current != null && position == shownPosition && !stale) return current.itemView
        val holder = holderFor(position)
        if (holder !== current) {
            hide()
            container.addView(holder.itemView, headerParams(holder.itemView))
            shown = holder
        }
        bind(holder, position)
        shownPosition = position
        stale = false
        val header = holder.itemView
        header.measure(
            View.MeasureSpec.makeMeasureSpec(header.layoutParams.width, View.MeasureSpec.EXACTLY),
            ViewGroup.getChildMeasureSpec(View.MeasureSpec.UNSPECIFIED, 0, header.layoutParams.height),
        )
        return header
    }

    private fun holderFor(position: Int): RecyclerView.ViewHolder {
        val source = checkNotNull(adapter)
        val type = source.getItemViewType(position)
        return holders[type] ?: source.createViewHolder(list, type).also { holders.put(type, it) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun bind(holder: RecyclerView.ViewHolder, position: Int) {
        (adapter as RecyclerView.Adapter<RecyclerView.ViewHolder>).onBindViewHolder(holder, position)
        styler.apply(holder.itemView)
        holder.itemView.isClickable = false
        holder.itemView.isLongClickable = false
    }

    private fun headerParams(header: View) = ConstraintLayout.LayoutParams(
        list.width - list.paddingLeft - list.paddingRight,
        header.layoutParams?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT,
    ).apply {
        leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID
        topToTop = ConstraintLayout.LayoutParams.PARENT_ID
        leftMargin = list.paddingLeft
    }

    fun hide() {
        shown?.let { container.removeView(it.itemView) }
        shown = null
        shownPosition = RecyclerView.NO_POSITION
    }
}
