package com.tecorb.vrsuperlistview

import kotlinx.coroutines.delay
import java.io.IOException

data class Post(val id: Int, val title: String, val body: String)

data class Message(val id: Int, val text: String, val isMine: Boolean)

class FakeRepository {
    var failNext = false
    var empty = false

    suspend fun page(page: Int, size: Int = 20): List<Int> {
        delay(600)
        if (failNext) {
            failNext = false
            throw IOException("Simulated failure")
        }
        if (empty || page > PAGES) return emptyList()
        val first = (page - 1) * size + 1
        return (first until first + size).toList()
    }

    companion object {
        const val PAGES = 5
    }
}
