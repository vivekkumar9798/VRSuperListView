package io.github.vivekkumar9798.superlist.compose.state

internal class UniqueRows<T> private constructor(
    private val rows: List<T>,
    private val sourceIndexes: List<Int>?,
    val sourceCount: Int,
) : List<T> by rows {

    fun sourceIndex(index: Int): Int = sourceIndexes?.get(index) ?: index

    companion object {
        fun <T> of(items: List<T>, key: (T) -> Any): UniqueRows<T> {
            val keys = HashSet<Any>(items.size)
            val indexes = items.indices.filter { keys.add(key(items[it])) }
            val rows = indexes.map(items::get)
            return UniqueRows(rows, indexes.takeIf { it.size < items.size }, items.size)
        }
    }
}
