package io.github.vivekkumar9798.superlist.sample.ui.list

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.compose.VRSuperGrid
import io.github.vivekkumar9798.superlist.compose.VRSuperList
import io.github.vivekkumar9798.superlist.compose.state.SuperListDefaults
import io.github.vivekkumar9798.superlist.compose.style.SuperListCard
import io.github.vivekkumar9798.superlist.compose.style.SuperListCardStyle
import io.github.vivekkumar9798.superlist.compose.swipe.SwipeToDismissItem
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.data.Category
import io.github.vivekkumar9798.superlist.sample.data.Post
import io.github.vivekkumar9798.superlist.sample.data.next
import io.github.vivekkumar9798.superlist.sample.ui.home.EXTRA_GRID
import io.github.vivekkumar9798.superlist.style.DividerVisibility

class ComposeListActivity : ComponentActivity() {
    val viewModel: FeedViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { FeedScreen(viewModel, startAsGrid = intent.getBooleanExtra(EXTRA_GRID, false), onBack = ::finish) } }
    }
}

@Composable
fun SampleTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = colorResource(R.color.brand_light), onPrimary = colorResource(R.color.brand_dark))
    } else {
        lightColorScheme(primary = colorResource(R.color.brand), onPrimary = colorResource(R.color.white))
    }
    MaterialTheme(colors, content = content)
}

@Composable
fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedScreen(viewModel: FeedViewModel, startAsGrid: Boolean, onBack: () -> Unit) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    var grid by rememberSaveable { mutableStateOf(startAsGrid) }
    var animation by rememberSaveable { mutableStateOf(ItemAnimation.SLIDE_UP) }
    var look by rememberSaveable { mutableStateOf(CardLook.SHADOW) }
    var divider by rememberSaveable { mutableStateOf(DividerVisibility.GONE) }
    val style = look.toStyle()
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (grid) R.string.compose_grid else R.string.compose_list)) },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    OptionsMenu(
                        viewModel = viewModel,
                        onToggleGrid = { grid = !grid },
                        onNextLook = { look = look.next() },
                        onNextDivider = {
                            divider = DividerVisibility.entries[(divider.ordinal + 1) % DividerVisibility.entries.size]
                            Toast.makeText(context, divider.name, Toast.LENGTH_SHORT).show()
                        },
                        onNextAnimation = {
                            animation = animation.next()
                            Toast.makeText(context, animation.name, Toast.LENGTH_SHORT).show()
                            viewModel.reload()
                        },
                    )
                },
            )
        },
    ) { insets ->
        val modifier = Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()).testTag("list")
        val listPadding = PaddingValues(12.dp, 12.dp, 12.dp, 12.dp + insets.calculateBottomPadding())
        if (grid) {
            VRSuperGrid(
                items = posts,
                key = { it.id },
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                empty = { EmptyServices(viewModel::loadServices) },
                modifier = modifier,
                controller = viewModel.controller,
                contentPadding = listPadding,
                itemAnimation = animation,
                onRefresh = viewModel::loadFirstPage,
                onRetry = viewModel::loadFirstPage,
                onLoadMoreBottom = viewModel::loadNextPage,
            ) { _, post -> SuperListCard(style = style) { PostCard(post) } }
        } else {
            VRSuperList(
                items = posts,
                key = { it.id },
                modifier = modifier,
                controller = viewModel.controller,
                contentPadding = listPadding,
                itemAnimation = animation,
                onRefresh = viewModel::loadFirstPage,
                onRetry = viewModel::loadFirstPage,
                onLoadMoreBottom = viewModel::loadNextPage,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                empty = { EmptyServices(viewModel::loadServices) },
                dividerVisibility = divider,
                divider = { HorizontalDivider(Modifier.padding(top = 12.dp)) },
            ) { _, post ->
                SwipeToDismissItem(
                    onDismiss = {
                        viewModel.delete(post)
                        true
                    },
                ) { SuperListCard(style = style) { PostRow(post) } }
            }
        }
    }
}

@Composable
private fun PostRow(post: Post) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CategoryIcon(post.category)
        Column {
            Text(post.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = post.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            PriceAndRating(post, Modifier.padding(top = 8.dp), Arrangement.spacedBy(16.dp))
        }
    }
}

@Composable
private fun PostCard(post: Post) {
    Column(Modifier.padding(16.dp)) {
        CategoryIcon(post.category)
        Text(
            text = post.title,
            modifier = Modifier.padding(top = 12.dp),
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = post.body,
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        PriceAndRating(post, Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween)
    }
}

@Composable
private fun CardLook.toStyle() = SuperListCardStyle(
    containerColor = colorResource(background),
    contentColor = colorResource(title),
    shape = RoundedCornerShape(cornerDp.dp),
    elevation = elevationDp.dp,
    border = if (stroke == 0) null else BorderStroke(1.dp, colorResource(stroke)),
    fontFamily = if (serif) FontFamily.Serif else null,
)

@Composable
private fun EmptyServices(onLoad: () -> Unit) {
    SuperListDefaults.Empty(
        text = stringResource(R.string.empty_title),
        message = stringResource(R.string.empty_message),
        icon = painterResource(R.drawable.ic_empty),
        buttonText = stringResource(R.string.empty_button),
        onButtonClick = onLoad,
    )
}

@Composable
private fun CategoryIcon(category: Category) {
    Icon(
        painter = painterResource(category.icon),
        contentDescription = null,
        modifier = Modifier.size(44.dp).background(colorResource(category.color), CircleShape).padding(10.dp),
        tint = Color.White,
    )
}

@Composable
private fun PriceAndRating(post: Post, modifier: Modifier, arrangement: Arrangement.Horizontal) {
    val style = MaterialTheme.typography.labelLarge
    Row(modifier, horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.price, post.price), color = MaterialTheme.colorScheme.primary, style = style)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_star),
                contentDescription = null,
                modifier = Modifier.padding(end = 4.dp).size(16.dp),
                tint = colorResource(R.color.star),
            )
            Text(post.rating.toString(), style = style)
        }
    }
}

@Composable
private fun OptionsMenu(
    viewModel: FeedViewModel,
    onToggleGrid: () -> Unit,
    onNextAnimation: () -> Unit,
    onNextLook: () -> Unit,
    onNextDivider: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val options = listOf(
        R.string.next_animation to onNextAnimation,
        R.string.next_look to onNextLook,
        R.string.next_divider to onNextDivider,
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
