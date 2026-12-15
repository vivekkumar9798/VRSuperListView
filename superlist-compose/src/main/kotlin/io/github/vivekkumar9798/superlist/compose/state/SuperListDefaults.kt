package io.github.vivekkumar9798.superlist.compose.state

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.vivekkumar9798.superlist.compose.R
import io.github.vivekkumar9798.superlist.model.LoadMoreState

public object SuperListDefaults {

    @Composable
    public fun Loading(modifier: Modifier = Modifier) {
        val label = stringResource(R.string.vrslc_loading)
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.semantics { contentDescription = label })
        }
    }

    @Composable
    public fun Empty(
        modifier: Modifier = Modifier,
        text: String = stringResource(R.string.vrslc_empty),
        message: String? = null,
        icon: Painter? = null,
        buttonText: String? = null,
        onButtonClick: () -> Unit = {},
        contentColor: Color = LocalContentColor.current,
        fontFamily: FontFamily? = null,
    ) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(96.dp))
            Text(
                text = text,
                color = contentColor,
                fontFamily = fontFamily,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            if (message != null) {
                Text(
                    text = message,
                    color = contentColor,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (buttonText != null) Button(onClick = onButtonClick) { Text(buttonText) }
        }
    }

    @Composable
    public fun Error(
        onRetry: (() -> Unit)?,
        modifier: Modifier = Modifier,
        text: String = stringResource(R.string.vrslc_error),
        retryText: String = stringResource(R.string.vrslc_retry),
    ) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text, textAlign = TextAlign.Center)
            if (onRetry != null) Button(onClick = onRetry) { Text(retryText) }
        }
    }

    @Composable
    public fun LoadMore(
        state: LoadMoreState,
        onRetry: () -> Unit,
        modifier: Modifier = Modifier,
        retryText: String = stringResource(R.string.vrslc_retry),
    ) {
        val label = stringResource(R.string.vrslc_loading)
        Box(modifier.fillMaxWidth().heightIn(min = 56.dp).padding(8.dp), contentAlignment = Alignment.Center) {
            if (state is LoadMoreState.Failed) {
                TextButton(onClick = onRetry) { Text(retryText) }
            } else {
                CircularProgressIndicator(Modifier.size(32.dp).semantics { contentDescription = label })
            }
        }
    }
}
