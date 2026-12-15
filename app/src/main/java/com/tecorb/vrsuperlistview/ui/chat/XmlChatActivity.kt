package com.tecorb.vrsuperlistview.ui.chat

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.tecorb.vrsuperlistview.R
import com.tecorb.vrsuperlistview.data.Message
import com.tecorb.vrsuperlistview.databinding.ActivityXmlChatBinding
import com.tecorb.vrsuperlistview.databinding.ItemChatLeftBinding
import com.tecorb.vrsuperlistview.databinding.ItemChatRightBinding
import com.tecorb.vrsuperlistview.ui.common.applyScreenInsets
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import kotlinx.coroutines.launch

class XmlChatActivity : AppCompatActivity() {
    val viewModel: ChatViewModel by viewModels()
    lateinit var binding: ActivityXmlChatBinding
        private set

    private val adapter = BindingListAdapter<Message, ViewBinding>(
        idOf = { it.id },
        typeOf = { if (it.isMine) MINE else THEIRS },
        inflate = { inflater, parent, type ->
            if (type == MINE) {
                ItemChatRightBinding.inflate(inflater, parent, false)
            } else {
                ItemChatLeftBinding.inflate(inflater, parent, false)
            }
        },
        bind = { row, message ->
            when (row) {
                is ItemChatRightBinding -> row.message.text = message.text
                is ItemChatLeftBinding -> row.message.text = message.text
            }
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityXmlChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyScreenInsets(binding.root, binding.list)
        binding.toolbar.setTitle(R.string.xml_chat)
        binding.toolbar.setNavigationOnClickListener { finish() }

        with(binding.list) {
            controller = viewModel.controller
            setAdapter(adapter)
            setOnRetryListener { viewModel.loadNewest() }
            setOnLoadMoreListener(Edge.TOP) { viewModel.loadOlder() }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.messages.collect(adapter::submitList) }
        }
    }

    private companion object {
        const val THEIRS = 0
        const val MINE = 1
    }
}
