package com.tecorb.vrsuperlistview.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tecorb.vrsuperlistview.data.FakeContent
import com.tecorb.vrsuperlistview.data.FakeRepository
import com.tecorb.vrsuperlistview.data.Message
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.Edge
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FakeRepository { FakeContent.messages(application).asReversed() }
    val controller = SuperListController()
    private val mutableMessages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = mutableMessages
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

    private suspend fun load(page: Int) = repository.page(page).asReversed()
}
