package io.github.vivekkumar9798.superlist.compose.log

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.log.SuperListLogger

public fun SuperListController.enableLogs(tag: String = "VRSuperList") {
    logger = SuperListLogger { Log.d(tag, it.toString()) }
}

public fun SuperListController.disableLogs() {
    logger = null
}

internal val LocalDismissLog = compositionLocalOf<(accepted: Boolean) -> Unit> { { } }

@Composable
internal fun LoggedRow(controller: SuperListController, index: Int, item: Any, content: @Composable () -> Unit) {
    val log = remember(controller, index, item) {
        { accepted: Boolean -> controller.log(SuperListEvent.ItemDismissed(index, item, accepted)) }
    }
    CompositionLocalProvider(LocalDismissLog provides log, content = content)
}
