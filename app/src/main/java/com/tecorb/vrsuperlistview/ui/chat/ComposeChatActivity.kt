package com.tecorb.vrsuperlistview.ui.chat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tecorb.vrsuperlistview.R
import com.tecorb.vrsuperlistview.ui.list.BackButton
import com.tecorb.vrsuperlistview.ui.list.SampleTheme
import io.github.vivekkumar9798.superlist.compose.VRSuperList

class ComposeChatActivity : ComponentActivity() {
    val viewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { ChatScreen(viewModel, onBack = ::finish) } }
    }
}

@Composable
private fun ChatScreen(viewModel: ChatViewModel, onBack: () -> Unit) {
    val items by viewModel.items.collectAsStateWithLifecycle(emptyList())
    val listState = rememberLazyListState()
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var sentId by rememberSaveable { mutableIntStateOf(0) }
    val last = items.lastOrNull()?.message

    LaunchedEffect(sentId, last?.id) {
        if (sentId > 0 && last?.id == sentId) listState.animateScrollToItem(items.lastIndex)
    }
    LaunchedEffect(keyboardOpen) {
        if (keyboardOpen && items.isNotEmpty()) listState.animateScrollToItem(items.lastIndex)
    }

    Scaffold(
        topBar = { ChatHeader(onBack) },
        bottomBar = {
            MessageInput(
                onSend = { text ->
                    viewModel.send(text)
                    sentId = viewModel.messages.value.lastOrNull()?.id ?: 0
                },
            )
        },
        containerColor = colorResource(R.color.chat_background),
    ) { insets ->
        VRSuperList(
            items = items,
            key = { it.message.id },
            modifier = Modifier.fillMaxSize().padding(insets).testTag("list"),
            controller = viewModel.controller,
            listState = listState,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            stackFromEnd = true,
            contentType = { it.message.isMine },
            onRetry = viewModel::loadNewest,
            onLoadMoreTop = viewModel::loadOlder,
        ) { _, item -> MessageRow(item) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatHeader(onBack: () -> Unit) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(40.dp).background(colorResource(R.color.teal), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.chat_initials),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Column {
                    Text(stringResource(R.string.chat_name), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.chat_online),
                        color = colorResource(R.color.online),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        },
        navigationIcon = { BackButton(onBack) },
    )
}

@Composable
private fun MessageRow(item: ChatItem) {
    val mine = item.message.isMine
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = if (item.startsGroup) 8.dp else 0.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        if (item.day != null) DayChip(item.day, Modifier.align(Alignment.CenterHorizontally))
        MessageBubble(item)
    }
}

@Composable
private fun DayChip(day: String, modifier: Modifier) {
    Text(
        text = day,
        modifier = modifier
            .padding(top = 12.dp, bottom = 8.dp)
            .background(colorResource(R.color.bubble_theirs), CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        color = colorResource(R.color.chat_meta),
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun MessageBubble(item: ChatItem) {
    val mine = item.message.isMine
    val corner = if (item.endsGroup) 4.dp else 18.dp
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomEnd = if (mine) corner else 18.dp,
        bottomStart = if (mine) 18.dp else corner,
    )
    Column(
        modifier = Modifier
            .background(if (mine) MaterialTheme.colorScheme.primary else colorResource(R.color.bubble_theirs), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = item.message.text,
            modifier = Modifier.widthIn(max = 264.dp),
            color = if (mine) MaterialTheme.colorScheme.onPrimary else colorResource(R.color.bubble_theirs_text),
        )
        Row(
            modifier = Modifier.padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.time,
                color = colorResource(if (mine) R.color.chat_meta_mine else R.color.chat_meta),
                style = MaterialTheme.typography.labelSmall,
            )
            if (mine) {
                Icon(
                    painter = painterResource(R.drawable.ic_done_all),
                    contentDescription = stringResource(R.string.chat_read),
                    modifier = Modifier.size(16.dp),
                    tint = colorResource(R.color.read_tick),
                )
            }
        }
    }
}

@Composable
private fun MessageInput(onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Surface {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.chat_hint)) },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
            FilledIconButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onSend(text)
                        text = ""
                    }
                },
                modifier = Modifier.padding(bottom = 4.dp).size(48.dp),
            ) { Icon(painterResource(R.drawable.ic_send), stringResource(R.string.chat_send)) }
        }
    }
}
