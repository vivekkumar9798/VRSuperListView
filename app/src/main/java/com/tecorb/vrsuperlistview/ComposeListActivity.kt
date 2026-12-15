package com.tecorb.vrsuperlistview

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vivekkumar9798.superlist.compose.SwipeToDismissItem
import io.github.vivekkumar9798.superlist.compose.VRSuperGrid
import io.github.vivekkumar9798.superlist.compose.VRSuperList

class ComposeListActivity : ComponentActivity() {
    val viewModel: FeedViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { FeedScreen(viewModel) } }
    }
}

@Composable
fun SampleTheme(content: @Composable () -> Unit) {
    MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(), content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedScreen(viewModel: FeedViewModel) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    var grid by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.compose_list)) },
                actions = { OptionsMenu(viewModel, onToggleGrid = { grid = !grid }) },
            )
        },
    ) { insets ->
        val modifier = Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()).testTag("list")
        val listPadding = PaddingValues(bottom = insets.calculateBottomPadding())
        if (grid) {
            VRSuperGrid(
                items = posts,
                key = { it.id },
                columns = GridCells.Fixed(2),
                modifier = modifier,
                controller = viewModel.controller,
                contentPadding = listPadding,
                onRefresh = viewModel::loadFirstPage,
                onRetry = viewModel::loadFirstPage,
                onLoadMoreBottom = viewModel::loadNextPage,
            ) { _, post -> PostRow(post) }
        } else {
            VRSuperList(
                items = posts,
                key = { it.id },
                modifier = modifier,
                controller = viewModel.controller,
                contentPadding = listPadding,
                onRefresh = viewModel::loadFirstPage,
                onRetry = viewModel::loadFirstPage,
                onLoadMoreBottom = viewModel::loadNextPage,
                divider = { HorizontalDivider() },
            ) { _, post ->
                SwipeToDismissItem(
                    onDismiss = {
                        viewModel.delete(post)
                        true
                    },
                    modifier = Modifier.animateItem(),
                ) { PostRow(post) }
            }
        }
    }
}

@Composable
private fun PostRow(post: Post) {
    Surface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(post.title, style = MaterialTheme.typography.titleMedium)
            Text(post.body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun OptionsMenu(viewModel: FeedViewModel, onToggleGrid: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val options = listOf(
        R.string.grid to onToggleGrid,
        R.string.empty to {
            viewModel.repository.empty = !viewModel.repository.empty
            viewModel.reload()
        },
        R.string.error to {
            viewModel.repository.failNext = true
            viewModel.reload()
        },
        R.string.fail_next to { viewModel.repository.failNext = true },
    )
    Box {
        TextButton(onClick = { open = true }) { Text(stringResource(R.string.options)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}
