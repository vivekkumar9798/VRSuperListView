package io.github.vivekkumar9798.superlist.sample.ui.showcase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.compose.VRSuperRow
import io.github.vivekkumar9798.superlist.compose.VRSuperStaggeredGrid
import io.github.vivekkumar9798.superlist.compose.style.SuperListCard
import io.github.vivekkumar9798.superlist.compose.style.SuperListCardStyle
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.data.Post
import io.github.vivekkumar9798.superlist.sample.ui.list.BackButton
import io.github.vivekkumar9798.superlist.sample.ui.list.SampleTheme

class ComposeShowcaseActivity : ComponentActivity() {
    private val viewModel: ShowcaseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { ShowcaseScreen(viewModel, onBack = ::finish) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShowcaseScreen(viewModel: ShowcaseViewModel, onBack: () -> Unit) {
    val showcase by viewModel.showcase.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.compose_showcase)) },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding())) {
            ModePicker(showcase.mode, viewModel::show)
            ShowcaseList(
                showcase = showcase,
                controller = viewModel.controller,
                padding = PaddingValues(12.dp, 12.dp, 12.dp, 12.dp + insets.calculateBottomPadding()),
                onMove = viewModel::move,
            )
        }
    }
}

@Composable
private fun ModePicker(selected: ShowcaseMode, onSelect: (ShowcaseMode) -> Unit) {
    val controller = remember { SuperListController().apply { showItems(isEmpty = false) } }
    VRSuperRow(
        items = ShowcaseMode.entries,
        key = { it.name },
        modifier = Modifier.fillMaxWidth().height(56.dp),
        controller = controller,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { _, mode ->
        FilterChip(
            selected = mode == selected,
            onClick = { onSelect(mode) },
            label = { Text(stringResource(mode.label)) },
        )
    }
}

@Composable
private fun ShowcaseList(
    showcase: Showcase,
    controller: SuperListController,
    padding: PaddingValues,
    onMove: (Int, Int) -> Unit,
) {
    val gap = Arrangement.spacedBy(8.dp)
    when (showcase.mode) {
        ShowcaseMode.CAROUSEL -> VRSuperRow(
            items = showcase.rows,
            key = { it.id },
            controller = controller,
            contentPadding = padding,
            horizontalArrangement = gap,
            snap = true,
        ) { _, row -> ShowcaseCard(row, Modifier.width(280.dp)) }
        ShowcaseMode.STAGGERED -> VRSuperStaggeredGrid(
            items = showcase.rows,
            key = { it.id },
            columns = StaggeredGridCells.Fixed(2),
            controller = controller,
            contentPadding = padding,
            verticalItemSpacing = 8.dp,
            horizontalArrangement = gap,
        ) { _, row -> ShowcaseCard(row) }
        ShowcaseMode.STICKY -> VRSuperList(
            items = showcase.rows,
            key = { it.id },
            controller = controller,
            contentPadding = padding,
            verticalArrangement = gap,
            isStickyHeader = { it is ShowcaseRow.Header },
        ) { _, row -> ShowcaseCard(row, wide = true) }
        ShowcaseMode.REORDER -> VRSuperList(
            items = showcase.rows,
            key = { it.id },
            controller = controller,
            contentPadding = padding,
            verticalArrangement = gap,
            onMove = onMove,
        ) { _, row -> ShowcaseCard(row, wide = true) }
    }
}

@Composable
private fun ShowcaseCard(row: ShowcaseRow, modifier: Modifier = Modifier, wide: Boolean = false) {
    SuperListCard(modifier, SuperListCardStyle(colorResource(R.color.card), elevation = 2.dp)) {
        when (row) {
            is ShowcaseRow.Header -> Text(
                text = row.title,
                modifier = Modifier.padding(12.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall,
            )
            is ShowcaseRow.Service -> if (wide) WideService(row.post) else TallService(row.post)
        }
    }
}

@Composable
private fun WideService(post: Post) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(post.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Price(post)
    }
}

@Composable
private fun TallService(post: Post) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painter = painterResource(post.category.icon),
            contentDescription = null,
            modifier = Modifier.size(44.dp).background(colorResource(post.category.color), CircleShape).padding(10.dp),
            tint = Color.White,
        )
        Text(post.title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = post.longBody(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Price(post)
    }
}

@Composable
private fun Price(post: Post) {
    Text(
        text = stringResource(R.string.price, post.price),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge,
    )
}
