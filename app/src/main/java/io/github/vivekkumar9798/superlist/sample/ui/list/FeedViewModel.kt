package io.github.vivekkumar9798.superlist.sample.ui.list

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.sample.data.FakeContent
import io.github.vivekkumar9798.superlist.sample.data.FakeRepository
import io.github.vivekkumar9798.superlist.sample.data.Post
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FeedViewModel(application: Application) : AndroidViewModel(application) {
    val repository = FakeRepository { FakeContent.posts(application) }
    val controller = SuperListController()
    private val mutablePosts = MutableStateFlow<List<Post>>(emptyList())
    val posts: StateFlow<List<Post>> = mutablePosts
    private var page = 1
    private var loading: Job? = null

    init {
        loadFirstPage()
    }

    fun reload() {
        controller.showLoading()
        loadFirstPage()
    }

    fun loadServices() {
        repository.empty = false
        reload()
    }

    fun loadFirstPage() {
        loading?.cancel()
        loading = viewModelScope.launch {
            try {
                val posts = repository.page(1)
                page = 1
                mutablePosts.value = posts
                controller.showItems(isEmpty = posts.isEmpty())
            } catch (e: IOException) {
                controller.showError(e)
            }
        }
    }

    fun loadNextPage() {
        loading?.cancel()
        loading = viewModelScope.launch {
            try {
                val posts = repository.page(page + 1)
                page++
                mutablePosts.update { it + posts }
                controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = posts.size)
            } catch (e: IOException) {
                controller.loadMoreFailed(Edge.BOTTOM, e)
            }
        }
    }

    fun delete(post: Post) = mutablePosts.update { it - post }
}
