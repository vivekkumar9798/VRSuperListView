package com.tecorb.vrsuperlistview.ui.chat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tecorb.vrsuperlistview.R
import com.tecorb.vrsuperlistview.data.Message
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreen(viewModel: ChatViewModel, onBack: () -> Unit) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.compose_chat)) },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { insets ->
        VRSuperList(
            items = messages,
            key = { it.id },
            modifier = Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()).testTag("list"),
            controller = viewModel.controller,
            contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 12.dp + insets.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            stackFromEnd = true,
            contentType = { it.isMine },
            onRetry = viewModel::loadNewest,
            onLoadMoreTop = viewModel::loadOlder,
        ) { _, message -> MessageBubble(message) }
    }
}

@Composable
private fun MessageBubble(message: Message) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isMine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            color = if (message.isMine) colors.primary else colors.surfaceVariant,
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(message.text, Modifier.widthIn(max = 280.dp).padding(12.dp))
        }
    }
}
