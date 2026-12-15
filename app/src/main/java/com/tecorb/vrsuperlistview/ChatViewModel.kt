package com.tecorb.vrsuperlistview

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.vivekkumar9798.superlist.Edge
import io.github.vivekkumar9798.superlist.SuperListController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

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
