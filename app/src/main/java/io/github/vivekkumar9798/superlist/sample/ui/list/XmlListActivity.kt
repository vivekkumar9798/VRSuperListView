package io.github.vivekkumar9798.superlist.sample.ui.list

import android.graphics.Typeface
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.sample.BuildConfig
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.data.Post
import io.github.vivekkumar9798.superlist.sample.data.next
import io.github.vivekkumar9798.superlist.sample.databinding.ActivityXmlListBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemPostBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemPostCardBinding
import io.github.vivekkumar9798.superlist.sample.ui.common.applyScreenInsets
import io.github.vivekkumar9798.superlist.sample.ui.home.EXTRA_GRID
import io.github.vivekkumar9798.superlist.style.DividerVisibility
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter
import kotlinx.coroutines.launch

class XmlListActivity : AppCompatActivity() {
    val viewModel: FeedViewModel by viewModels()
    lateinit var binding: ActivityXmlListBinding
        private set

    private var look = CardLook.SHADOW

    private val adapter = BindingListAdapter<Post, ViewBinding>(
        idOf = { it.id },
        typeOf = { if (binding.list.spanCount > 1) CARD else ROW },
        inflate = { inflater, parent, type ->
            if (type == CARD) {
                ItemPostCardBinding.inflate(inflater, parent, false)
            } else {
                ItemPostBinding.inflate(inflater, parent, false)
            }
        },
        bind = { item, post ->
            when (item) {
                is ItemPostCardBinding -> show(post, item.icon, item.title, item.body, item.price, item.rating)
                is ItemPostBinding -> show(post, item.icon, item.title, item.body, item.price, item.rating)
            }
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityXmlListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyScreenInsets(binding.root, binding.list)
        with(binding.list) {
            controller = viewModel.controller
            if (BuildConfig.DEBUG) enableLogs()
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
        binding.list.setEmptyTitle(getString(R.string.empty_title))
        binding.list.setEmptyMessage(getString(R.string.empty_message))
        binding.list.setEmptyIcon(R.drawable.ic_empty)
        binding.list.setEmptyButton(getString(R.string.empty_button), viewModel::loadServices)
        showLook()
        setUpToolbar()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.posts.collect(adapter::submitList) }
        }
    }

    private fun showLook() {
        val stroke = if (look.stroke == 0) null else getColor(look.stroke)
        with(binding.list) {
            setItemBackgroundColor(getColor(look.background))
            setItemCornerRadius(look.cornerDp)
            setItemElevation(look.elevationDp)
            setItemStroke(stroke)
            setItemFont(if (look.serif) Typeface.SERIF else null)
            setItemTextColor(getColor(look.title), R.id.title)
        }
    }

    private fun showNextDivider() = with(binding.list) {
        when (dividerVisibility) {
            DividerVisibility.GONE -> showDivider()
            DividerVisibility.VISIBLE -> hideDivider()
            DividerVisibility.INVISIBLE -> goneDivider()
        }
        Toast.makeText(context, dividerVisibility.name, Toast.LENGTH_SHORT).show()
    }

    private fun showTitle() =
        binding.toolbar.setTitle(if (binding.list.spanCount > 1) R.string.xml_grid else R.string.xml_list)

    private fun setUpToolbar() {
        showTitle()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.menu_list)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.animation -> {
                    binding.list.itemAnimation = binding.list.itemAnimation.next()
                    Toast.makeText(this, binding.list.itemAnimation.name, Toast.LENGTH_SHORT).show()
                    viewModel.reload()
                }
                R.id.look -> {
                    look = look.next()
                    showLook()
                }
                R.id.divider -> showNextDivider()
                R.id.grid -> {
                    binding.list.spanCount = if (binding.list.spanCount == 1) 2 else 1
                    showTitle()
                }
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

    private fun show(post: Post, icon: ImageView, title: TextView, body: TextView, price: TextView, rating: TextView) {
        icon.setImageResource(post.category.icon)
        icon.backgroundTintList = ContextCompat.getColorStateList(this, post.category.color)
        title.text = post.title
        body.text = post.body
        price.text = getString(R.string.price, post.price)
        rating.text = post.rating.toString()
    }

    private companion object {
        const val ROW = 0
        const val CARD = 1
    }
}
