package io.github.vivekkumar9798.superlist.sample.ui.chat

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import io.github.vivekkumar9798.superlist.sample.data.Message
import java.util.Date

data class ChatItem(
    val message: Message,
    val time: String,
    val day: String?,
    val startsGroup: Boolean,
    val endsGroup: Boolean,
)

fun List<Message>.toChatItems(context: Context): List<ChatItem> {
    val timeFormat = DateFormat.getTimeFormat(context)
    val days = map { dayOf(it) }
    return mapIndexed { index, message ->
        val newDay = days.getOrNull(index - 1) != days[index]
        val nextIsNewDay = days.getOrNull(index + 1) != days[index]
        ChatItem(
            message = message,
            time = timeFormat.format(Date(message.sentAt)),
            day = days[index].takeIf { newDay },
            startsGroup = newDay || getOrNull(index - 1)?.isMine != message.isMine,
            endsGroup = nextIsNewDay || getOrNull(index + 1)?.isMine != message.isMine,
        )
    }
}

private fun dayOf(message: Message): String = DateUtils.getRelativeTimeSpanString(
    message.sentAt,
    System.currentTimeMillis(),
    DateUtils.DAY_IN_MILLIS,
).toString()
