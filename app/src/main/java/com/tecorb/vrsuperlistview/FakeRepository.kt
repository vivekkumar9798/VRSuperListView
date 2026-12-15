package com.tecorb.vrsuperlistview

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException

class FakeRepository<T>(private val pageSize: Int = 20, private val source: () -> List<T>) {
    var failNext = false
    var empty = false
    private val pages by lazy { source().chunked(pageSize) }

    suspend fun page(page: Int): List<T> {
        delay(600)
        if (failNext) {
            failNext = false
            throw IOException("Simulated failure")
        }
        if (empty) return emptyList()
        return withContext(Dispatchers.IO) { pages.getOrElse(page - 1) { emptyList() } }
    }
}
