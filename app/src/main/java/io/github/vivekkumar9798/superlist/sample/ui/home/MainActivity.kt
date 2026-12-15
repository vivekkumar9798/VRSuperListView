package io.github.vivekkumar9798.superlist.sample.ui.home

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.databinding.ActivityMainBinding
import io.github.vivekkumar9798.superlist.sample.databinding.ItemDemoBinding
import io.github.vivekkumar9798.superlist.sample.ui.chat.ComposeChatActivity
import io.github.vivekkumar9798.superlist.sample.ui.chat.XmlChatActivity
import io.github.vivekkumar9798.superlist.sample.ui.expandable.ComposeExpandableActivity
import io.github.vivekkumar9798.superlist.sample.ui.expandable.XmlExpandableActivity
import io.github.vivekkumar9798.superlist.sample.ui.list.ComposeListActivity
import io.github.vivekkumar9798.superlist.sample.ui.list.XmlListActivity
import io.github.vivekkumar9798.superlist.sample.ui.showcase.ComposeShowcaseActivity
import io.github.vivekkumar9798.superlist.sample.ui.showcase.XmlShowcaseActivity
import io.github.vivekkumar9798.superlist.view.adapter.BindingListAdapter

const val EXTRA_GRID = "grid"

private data class Demo(
    @param:StringRes val title: Int,
    @param:StringRes val subtitle: Int,
    @param:DrawableRes val icon: Int,
    @param:ColorRes val color: Int,
    val screen: Class<out Activity>,
    val grid: Boolean = false,
)

private val demos = listOf(
    Demo(R.string.xml_list, R.string.list_subtitle, R.drawable.ic_list, R.color.indigo, XmlListActivity::class.java),
    Demo(R.string.compose_list, R.string.list_subtitle, R.drawable.ic_list, R.color.pink, ComposeListActivity::class.java),
    Demo(R.string.xml_grid, R.string.grid_subtitle, R.drawable.ic_grid, R.color.teal, XmlListActivity::class.java, true),
    Demo(R.string.compose_grid, R.string.grid_subtitle, R.drawable.ic_grid, R.color.orange, ComposeListActivity::class.java, true),
    Demo(R.string.xml_chat, R.string.chat_subtitle, R.drawable.ic_chat, R.color.blue, XmlChatActivity::class.java),
    Demo(R.string.compose_chat, R.string.chat_subtitle, R.drawable.ic_chat, R.color.violet, ComposeChatActivity::class.java),
    Demo(R.string.xml_expandable, R.string.expandable_subtitle, R.drawable.ic_expandable, R.color.pink, XmlExpandableActivity::class.java),
    Demo(R.string.compose_expandable, R.string.expandable_subtitle, R.drawable.ic_expandable, R.color.indigo, ComposeExpandableActivity::class.java),
    Demo(R.string.xml_showcase, R.string.showcase_subtitle, R.drawable.ic_showcase, R.color.orange, XmlShowcaseActivity::class.java),
    Demo(R.string.compose_showcase, R.string.showcase_subtitle, R.drawable.ic_showcase, R.color.teal, ComposeShowcaseActivity::class.java),
)

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding
        private set

    private val adapter = BindingListAdapter<Demo, ItemDemoBinding>(
        idOf = { it.title },
        inflate = { inflater, parent, _ -> ItemDemoBinding.inflate(inflater, parent, false) },
        bind = { card, demo ->
            card.root.backgroundTintList = ContextCompat.getColorStateList(this, demo.color)
            card.icon.setImageResource(demo.icon)
            card.title.setText(demo.title)
            card.subtitle.setText(demo.subtitle)
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()

        with(binding.demos) {
            setAdapter(adapter)
            setOnItemClickListener { position -> open(demos[position]) }
            adapter.submitList(demos)
            controller.showItems(isEmpty = false)
        }
    }

    private fun open(demo: Demo) {
        startActivity(Intent(this, demo.screen).putExtra(EXTRA_GRID, demo.grid))
    }

    private fun applyInsets() {
        val headerPadding = binding.header.paddingTop
        val listPadding = binding.demos.recyclerView.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, right = bars.right)
            binding.header.updatePadding(top = headerPadding + bars.top)
            binding.demos.recyclerView.updatePadding(bottom = listPadding + bars.bottom)
            insets
        }
    }
}
