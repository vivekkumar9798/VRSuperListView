package com.tecorb.vrsuperlistview

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tecorb.vrsuperlistview.databinding.ActivityXmlListBinding
import com.tecorb.vrsuperlistview.databinding.ItemPostBinding
import io.github.vivekkumar9798.superlist.Edge
import io.github.vivekkumar9798.superlist.view.BindingListAdapter
import kotlinx.coroutines.launch

class XmlListActivity : AppCompatActivity() {
    val viewModel: FeedViewModel by viewModels()
    lateinit var binding: ActivityXmlListBinding
        private set

    private val adapter = BindingListAdapter<Post, ItemPostBinding>(
        idOf = { it.id },
        inflate = { inflater, parent, _ -> ItemPostBinding.inflate(inflater, parent, false) },
        bind = { row, post ->
            row.icon.setImageResource(post.category.icon)
            row.icon.backgroundTintList = ContextCompat.getColorStateList(this, post.category.color)
            row.title.text = post.title
            row.body.text = post.body
            row.price.text = getString(R.string.price, post.price)
            row.rating.text = post.rating.toString()
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityXmlListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyScreenInsets(binding.root, binding.list)
        setUpToolbar()

        with(binding.list) {
            controller = viewModel.controller
            if (intent.getBooleanExtra(EXTRA_GRID, false)) spanCount = 2
            setAdapter(adapter)
            setOnRefreshListener { viewModel.loadFirstPage() }
            setOnRetryListener { viewModel.loadFirstPage() }
            setOnLoadMoreListener(Edge.BOTTOM) { viewModel.loadNextPage() }
            setOnItemClickListener { position ->
                Toast.makeText(context, adapter.currentList[position].title, Toast.LENGTH_SHORT).show()
            }
            enableSwipeToDismiss { position ->
                viewModel.delete(adapter.currentList[position])
                true
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.posts.collect(adapter::submitList) }
        }
    }

    private fun setUpToolbar() {
        binding.toolbar.setTitle(R.string.xml_list)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.list)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.grid -> binding.list.spanCount = if (binding.list.spanCount == 1) 2 else 1
                R.id.empty -> {
                    viewModel.repository.empty = !viewModel.repository.empty
                    viewModel.reload()
                }
                R.id.error -> {
                    viewModel.repository.failNext = true
                    viewModel.reload()
                }
                R.id.fail_next -> viewModel.repository.failNext = true
            }
            true
        }
    }
}
