package io.github.vivekkumar9798.superlist.view

import android.app.Activity
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import java.time.Duration
import org.junit.Assert.assertEquals
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

internal data class Row(val id: Int, val text: String = "Row $id")

internal fun rows(range: IntRange) = range.map { Row(it) }

internal class RowBinding(private val view: View) : ViewBinding {
    override fun getRoot(): View = view
}

internal fun inflateRow(inflater: LayoutInflater, parent: ViewGroup, layout: Int) =
    RowBinding(inflater.inflate(layout, parent, false))

internal fun rowAdapter() = BindingListAdapter<Row, RowBinding>(
    idOf = { it.id },
    inflate = { inflater, parent, _ -> inflateRow(inflater, parent, android.R.layout.simple_list_item_1) },
    bind = { binding, row -> (binding.root as TextView).text = row.text },
)

internal fun newActivity(): Activity = Robolectric.buildActivity(Activity::class.java).setup().get()

internal fun idle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40))

internal fun BindingListAdapter<Row, RowBinding>.submitAndWait(items: List<Row>) {
    var done = false
    submitList(items) { done = true }
    repeat(500) {
        idle()
        if (done) return
        Thread.sleep(10)
    }
    error("diff did not finish")
}

internal fun RecyclerView.rowAt(position: Int): View =
    checkNotNull(findViewHolderForAdapterPosition(position)) { "row $position is not laid out" }.itemView

internal fun RecyclerView.jumpTo(position: Int) {
    scrollToPosition(position)
    idle()
    assertEquals(true, findViewHolderForAdapterPosition(position) != null)
}
