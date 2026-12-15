package io.github.vivekkumar9798.superlist.sample.ui.showcase

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.data.Post
import io.github.vivekkumar9798.superlist.sample.databinding.ActivityXmlShowcaseBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemModeBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemPostCardBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemSectionHeaderBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemServiceChildBinding
import io.github.vivekkumar9798.superlist.sample.ui.common.applyScreenInsets
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import kotlinx.coroutines.launch

class XmlShowcaseActivity : AppCompatActivity() {
    private data class Mode(val mode: ShowcaseMode, val selected: Boolean)

    private val viewModel: ShowcaseViewModel by viewModels()
    private lateinit var binding: ActivityXmlShowcaseBinding
    private var mode: ShowcaseMode? = null

    private val modes = BindingListAdapter<Mode, ItemModeBinding>(
        idOf = { it.mode },
        inflate = { inflater, parent, _ -> ItemModeBinding.inflate(inflater, parent, false) },
        bind = { row, item ->
            val background = if (item.selected) R.color.brand else R.color.card
            row.label.setText(item.mode.label)
            row.label.backgroundTintList = ContextCompat.getColorStateList(this, background)
            row.label.setTextColor(getColor(if (item.selected) R.color.white else R.color.card_title))
        },
    )

    private val adapter = BindingListAdapter<ShowcaseRow, ViewBinding>(
        idOf = { it.id },
        typeOf = { row ->
            when {
                row is ShowcaseRow.Header -> HEADER
                mode == ShowcaseMode.CAROUSEL -> PAGE
                mode == ShowcaseMode.STAGGERED -> CARD
                else -> ROW
            }
        },
        inflate = ::inflateRow,
        bind = { row, item ->
            when (row) {
                is ItemSectionHeaderBinding -> row.header.text = (item as ShowcaseRow.Header).title
                is ItemPostCardBinding -> showCard(row, (item as ShowcaseRow.Service).post)
                is ItemServiceChildBinding -> {
                    val post = (item as ShowcaseRow.Service).post
                    row.title.text = post.title
                    row.price.text = getString(R.string.price, post.price)
                }
            }
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityXmlShowcaseBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyScreenInsets(binding.root, binding.list)
        binding.toolbar.setTitle(R.string.xml_showcase)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.modes.setAdapter(modes)
        binding.modes.controller.showItems(isEmpty = false)
        binding.modes.setOnItemClickListener { viewModel.show(ShowcaseMode.entries[it]) }
        binding.list.controller = viewModel.controller
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.showcase.collect(::show) }
        }
    }

    private fun show(showcase: Showcase) {
        if (mode != showcase.mode) {
            mode = showcase.mode
            modes.submitList(ShowcaseMode.entries.map { Mode(it, it == showcase.mode) })
            adapter.submitList(null)
            applyMode(showcase.mode)
        }
        adapter.submitList(showcase.rows)
    }

    private fun applyMode(mode: ShowcaseMode) = with(binding.list) {
        setAdapter(null)
        isHorizontal = mode == ShowcaseMode.CAROUSEL
        isSnapEnabled = mode == ShowcaseMode.CAROUSEL
        isStaggered = mode == ShowcaseMode.STAGGERED
        spanCount = if (mode == ShowcaseMode.STAGGERED) 2 else 1
        setStickyHeader(
            if (mode == ShowcaseMode.STICKY) {
                { position -> adapter.currentList.getOrNull(position) is ShowcaseRow.Header }
            } else {
                null
            },
        )
        if (mode == ShowcaseMode.REORDER) {
            enableDragToReorder { from, to ->
                viewModel.move(from, to)
                true
            }
        } else {
            disableDragToReorder()
        }
        setAdapter(adapter)
    }

    private fun inflateRow(inflater: LayoutInflater, parent: ViewGroup, type: Int): ViewBinding = when (type) {
        HEADER -> ItemSectionHeaderBinding.inflate(inflater, parent, false)
        ROW -> ItemServiceChildBinding.inflate(inflater, parent, false)
        else -> ItemPostCardBinding.inflate(inflater, parent, false).also {
            it.body.minLines = 1
            it.body.maxLines = Int.MAX_VALUE
            if (type == PAGE) it.root.layoutParams.width = resources.getDimensionPixelSize(R.dimen.carousel_card)
        }
    }

    private fun showCard(row: ItemPostCardBinding, post: Post) {
        row.icon.setImageResource(post.category.icon)
        row.icon.backgroundTintList = ContextCompat.getColorStateList(this, post.category.color)
        row.title.text = post.title
        row.body.text = post.longBody()
        row.price.text = getString(R.string.price, post.price)
        row.rating.text = post.rating.toString()
    }

    private companion object {
        const val HEADER = 0
        const val PAGE = 1
        const val CARD = 2
        const val ROW = 3
    }
}
