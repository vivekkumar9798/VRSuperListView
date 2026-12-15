package io.github.vivekkumar9798.superlist.view

import android.app.Activity
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.junit.Assert.assertEquals
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

internal data class Row(val id: Int, val text: String = "Row $id")

internal fun rows(range: IntRange) = range.map { Row(it) }

internal fun rowAdapter() = SimpleListAdapter<Row>(
    idOf = { it.id },
    layoutFor = { android.R.layout.simple_list_item_1 },
    bind = { view, row -> (view as TextView).text = row.text },
)

internal fun newActivity(): Activity = Robolectric.buildActivity(Activity::class.java).setup().get()

internal fun idle() = shadowOf(Looper.getMainLooper()).idle()

internal fun SimpleListAdapter<Row>.submitAndWait(items: List<Row>) {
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
