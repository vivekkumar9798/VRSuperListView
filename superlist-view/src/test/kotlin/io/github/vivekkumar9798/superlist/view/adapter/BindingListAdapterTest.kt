package io.github.vivekkumar9798.superlist.view.adapter

import android.view.View
import android.widget.FrameLayout
import io.github.vivekkumar9798.superlist.view.Row
import io.github.vivekkumar9798.superlist.view.RowBinding
import io.github.vivekkumar9798.superlist.view.inflateRow
import io.github.vivekkumar9798.superlist.view.newActivity
import io.github.vivekkumar9798.superlist.view.rowAdapter
import io.github.vivekkumar9798.superlist.view.rows
import io.github.vivekkumar9798.superlist.view.submitAndWait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BindingListAdapterTest {
    @Test fun `adapter uses a binding per item type`() {
        val bound = mutableListOf<Int>()
        val adapter = BindingListAdapter<Row, RowBinding>(
            idOf = { it.id },
            inflate = ::inflateRow,
            typeOf = { if (it.id == 1) android.R.layout.simple_list_item_1 else android.R.layout.simple_list_item_2 },
            bind = { _, row -> bound += row.id },
        )
        adapter.submitAndWait(rows(1..2))
        assertNotEquals(adapter.getItemViewType(0), adapter.getItemViewType(1))
        val parent = FrameLayout(newActivity())
        val holders = (0..1).map { position ->
            adapter.onCreateViewHolder(parent, adapter.getItemViewType(position))
                .also { adapter.onBindViewHolder(it, position) }
        }
        assertEquals(listOf(1, 2), bound)
        assertEquals(null, holders[0].itemView.findViewById<View>(android.R.id.text2))
    }

    @Test fun `only changed rows are updated`() {
        val adapter = rowAdapter()
        adapter.submitAndWait(rows(1..3))
        val changed = mutableListOf<Int>()
        adapter.registerAdapterDataObserver(object : androidx.recyclerview.widget.RecyclerView.AdapterDataObserver() {
            override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) {
                repeat(itemCount) { changed += positionStart + it }
            }
        })
        adapter.submitAndWait(listOf(Row(1), Row(2, "edited"), Row(3)))
        assertEquals(listOf(1), changed)
    }
}
