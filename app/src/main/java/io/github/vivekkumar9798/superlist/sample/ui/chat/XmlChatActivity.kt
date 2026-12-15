package io.github.vivekkumar9798.superlist.sample.ui.chat

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.databinding.ActivityXmlChatBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemChatLeftBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemChatRightBinding
import io.github.vivekkumar9798.superlist.sample.ui.common.applyChatInsets
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import kotlinx.coroutines.launch

class XmlChatActivity : AppCompatActivity() {
    val viewModel: ChatViewModel by viewModels()
    lateinit var binding: ActivityXmlChatBinding
        private set

    private var sending = false

    private val adapter = BindingListAdapter<ChatItem, ViewBinding>(
        idOf = { it.message.id },
        typeOf = { if (it.message.isMine) MINE else THEIRS },
        inflate = { inflater, parent, type ->
            if (type == MINE) {
                ItemChatRightBinding.inflate(inflater, parent, false)
            } else {
                ItemChatLeftBinding.inflate(inflater, parent, false)
            }
        },
        bind = { row, item ->
            when (row) {
                is ItemChatRightBinding -> {
                    val shape = if (item.endsGroup) R.drawable.bg_bubble_right_end else R.drawable.bg_bubble
                    row.bubble.setBackgroundResource(shape)
                    show(item, row.root, row.day, row.message, row.time)
                }
                is ItemChatLeftBinding -> {
                    val shape = if (item.endsGroup) R.drawable.bg_bubble_left_end else R.drawable.bg_bubble
                    row.bubble.setBackgroundResource(shape)
                    show(item, row.root, row.day, row.message, row.time)
                }
            }
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityXmlChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyChatInsets(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        with(binding.list) {
            controller = viewModel.controller
            setAdapter(adapter)
            setOnRetryListener { viewModel.loadNewest() }
            setOnLoadMoreListener(Edge.TOP) { viewModel.loadOlder() }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.items.collect(::showItems) }
        }
        binding.send.setOnClickListener {
            sending = true
            viewModel.send(binding.input.text.toString())
            binding.input.text.clear()
        }
    }

    private fun showItems(items: List<ChatItem>) = adapter.submitList(items) {
        if (sending && items.isNotEmpty()) binding.list.recyclerView.scrollToPosition(items.lastIndex)
        sending = false
    }

    private fun show(item: ChatItem, root: View, day: TextView, message: TextView, time: TextView) {
        root.updatePadding(top = if (item.startsGroup) resources.getDimensionPixelSize(R.dimen.chat_group_gap) else 0)
        day.isVisible = item.day != null
        day.text = item.day
        message.text = item.message.text
        time.text = item.time
    }

    private companion object {
        const val THEIRS = 0
        const val MINE = 1
    }
}
