package io.github.vivekkumar9798.superlist.sample.ui.expandable

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vivekkumar9798.superlist.compose.VRExpandableList
import io.github.vivekkumar9798.superlist.compose.style.SuperListCard
import io.github.vivekkumar9798.superlist.compose.style.SuperListCardStyle
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.data.Post
import io.github.vivekkumar9798.superlist.sample.data.ServiceSection
import io.github.vivekkumar9798.superlist.sample.ui.list.BackButton
import io.github.vivekkumar9798.superlist.sample.ui.list.SampleTheme

class ComposeExpandableActivity : ComponentActivity() {
    private val viewModel: ExpandableViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { ExpandableScreen(viewModel, onBack = ::finish) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandableScreen(viewModel: ExpandableViewModel, onBack: () -> Unit) {
    val open by viewModel.expansion.expandedIds.collectAsStateWithLifecycle()
    val style = SuperListCardStyle(containerColor = colorResource(R.color.card), elevation = 2.dp)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.compose_expandable)) },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    val allOpen = open.size == viewModel.sections.size
                    TextButton(onClick = { if (allOpen) viewModel.expansion.collapseAll() else viewModel.expandAll() }) {
                        Text(stringResource(if (allOpen) R.string.collapse_all else R.string.expand_all))
                    }
                },
            )
        },
    ) { insets ->
        VRExpandableList(
            groups = viewModel.sections,
            groupKey = { it.category },
            childrenOf = { it.services },
            childKey = { it.id },
            modifier = Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()),
            expansion = viewModel.expansion,
            controller = viewModel.controller,
            contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 12.dp + insets.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            groupContent = { section, expanded, toggle ->
                SuperListCard(style = style) { GroupRow(section, expanded, Modifier.clickable(onClick = toggle)) }
            },
            childContent = { _, post -> SuperListCard(style = style) { ServiceRow(post) } },
        )
    }
}

@Composable
private fun GroupRow(section: ServiceSection, expanded: Boolean, modifier: Modifier) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Row(
        modifier = modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(section.category.icon),
            contentDescription = null,
            modifier = Modifier
                .size(44.dp)
                .background(colorResource(section.category.color), CircleShape)
                .padding(10.dp),
            tint = Color.White,
        )
        Column(Modifier.weight(1f)) {
            val count = section.services.size
            Text(section.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = pluralStringResource(R.plurals.service_count, count, count),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Icon(painterResource(R.drawable.ic_expand), contentDescription = null, modifier = Modifier.rotate(rotation))
    }
}

@Composable
private fun ServiceRow(post: Post) {
    Row(
        modifier = Modifier.padding(start = 28.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(post.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(R.string.price, post.price),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
