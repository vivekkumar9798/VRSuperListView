package com.tecorb.vrsuperlistview.ui.expandable

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.tecorb.vrsuperlistview.R
import com.tecorb.vrsuperlistview.data.Post
import com.tecorb.vrsuperlistview.data.ServiceSection
import com.tecorb.vrsuperlistview.databinding.ActivityXmlExpandableBinding
import com.tecorb.vrsuperlistview.databinding.ItemServiceChildBinding
import com.tecorb.vrsuperlistview.databinding.ItemServiceGroupBinding
import com.tecorb.vrsuperlistview.ui.common.applyScreenInsets
import io.github.vivekkumar9798.superlist.view.expansion.ExpandableAdapter

class XmlExpandableActivity : AppCompatActivity() {
    private val viewModel: ExpandableViewModel by viewModels()
    private lateinit var binding: ActivityXmlExpandableBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityXmlExpandableBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyScreenInsets(binding.root, binding.list)
        setUpToolbar()

        val adapter = ExpandableAdapter<ServiceSection, Post, ItemServiceGroupBinding, ItemServiceChildBinding>(
            expansion = viewModel.expansion,
            groupId = { it.category },
            childrenOf = { it.services },
            childId = { it.id },
            inflateGroup = { inflater, parent -> ItemServiceGroupBinding.inflate(inflater, parent, false) },
            inflateChild = { inflater, parent -> ItemServiceChildBinding.inflate(inflater, parent, false) },
            bindGroup = ::showGroup,
            bindChild = { row, _, post ->
                row.title.text = post.title
                row.price.text = getString(R.string.price, post.price)
            },
            onChildClick = { _, post -> Toast.makeText(this, post.title, Toast.LENGTH_SHORT).show() },
        )
        binding.list.controller = viewModel.controller
        binding.list.setAdapter(adapter)
        adapter.submitGroups(viewModel.sections)
    }

    private fun showGroup(row: ItemServiceGroupBinding, section: ServiceSection, expanded: Boolean) {
        val count = section.services.size
        row.icon.setImageResource(section.category.icon)
        row.icon.backgroundTintList = ContextCompat.getColorStateList(this, section.category.color)
        row.title.text = section.title
        row.count.text = resources.getQuantityString(R.plurals.service_count, count, count)
        row.arrow.animate().rotation(if (expanded) 180f else 0f)
    }

    private fun setUpToolbar() {
        binding.toolbar.setTitle(R.string.xml_expandable)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.menu_expandable)
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.expand_all) viewModel.expandAll() else viewModel.expansion.collapseAll()
            true
        }
    }
}
