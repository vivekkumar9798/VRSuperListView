package com.tecorb.vrsuperlistview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vivekkumar9798.superlist.Edge
import io.github.vivekkumar9798.superlist.SuperListController
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class FeedViewModel : ViewModel() {
    val repository = FakeRepository()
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

    fun loadFirstPage() {
        loading?.cancel()
        loading = viewModelScope.launch {
            try {
                val posts = repository.page(1).map(::post)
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
                val posts = repository.page(page + 1).map(::post)
                page++
                mutablePosts.update { it + posts }
                controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = posts.size)
            } catch (e: IOException) {
                controller.loadMoreFailed(Edge.BOTTOM, e)
            }
        }
    }

    fun delete(post: Post) = mutablePosts.update { it - post }

    private fun post(id: Int) = Post(id, "Post $id", "Swipe sideways to remove this post")
}
