package io.github.vivekkumar9798.superlist.sample.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.sample.data.FakeContent
import io.github.vivekkumar9798.superlist.sample.data.FakeRepository
import io.github.vivekkumar9798.superlist.sample.data.Message
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FakeRepository { FakeContent.messages(application).asReversed() }
    val controller = SuperListController()
    private val mutableMessages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = mutableMessages
    val items: Flow<List<ChatItem>> = messages.map { it.toChatItems(application) }.flowOn(Dispatchers.Default)
    private var page = 1

    init {
        loadNewest()
    }

    fun loadNewest() {
        viewModelScope.launch {
            try {
                val newest = load(1)
                mutableMessages.value = newest
                controller.showItems(isEmpty = newest.isEmpty())
            } catch (e: IOException) {
                controller.showError(e)
            }
        }
    }

    fun loadOlder() {
        viewModelScope.launch {
            try {
                val older = load(page + 1)
                page++
                mutableMessages.update { older + it }
                controller.loadMoreSucceeded(Edge.TOP, addedCount = older.size)
            } catch (e: IOException) {
                controller.loadMoreFailed(Edge.TOP, e)
            }
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || controller.state.value.content == ContentState.Loading) return
        mutableMessages.update {
            it + Message((it.lastOrNull()?.id ?: 0) + 1, trimmed, isMine = true, System.currentTimeMillis())
        }
    }

    private suspend fun load(page: Int) = repository.page(page).asReversed()
}
