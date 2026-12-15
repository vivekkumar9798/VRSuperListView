package io.github.vivekkumar9798.superlist.sample.data

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.sample.R
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

enum class Category(@param:DrawableRes val icon: Int, @param:ColorRes val color: Int) {
    PLUMBING(R.drawable.ic_plumbing, R.color.blue),
    ELECTRICAL(R.drawable.ic_electrical, R.color.orange),
    PAINTING(R.drawable.ic_painting, R.color.pink),
    REPAIR(R.drawable.ic_repair, R.color.indigo),
    MOVING(R.drawable.ic_moving, R.color.violet),
    CLEANING(R.drawable.ic_cleaning, R.color.teal),
}

data class Post(
    val id: Int,
    val category: Category,
    val title: String,
    val body: String,
    val price: Int,
    val rating: Double,
)

data class ServiceSection(val category: Category, val services: List<Post>) {
    val title: String = category.name.lowercase().replaceFirstChar { it.uppercase() }
}

data class Message(val id: Int, val text: String, val isMine: Boolean, val sentAt: Long)

fun ItemAnimation.next(): ItemAnimation = ItemAnimation.entries[(ordinal + 1) % ItemAnimation.entries.size]

object FakeContent {
    private const val CHAT_SIZE = 60

    fun posts(context: Context): List<Post> = read(context, "services.json") {
        Post(
            id = it.getInt("id"),
            category = Category.valueOf(it.getString("category").uppercase()),
            title = it.getString("title"),
            body = it.getString("body"),
            price = it.getInt("price"),
            rating = it.getDouble("rating"),
        )
    }

    fun messages(context: Context): List<Message> = read(context, "chat.json") {
        val id = it.getInt("id")
        Message(id, it.getString("text"), it.getBoolean("mine"), sentAt(id))
    }

    fun sections(context: Context): List<ServiceSection> = posts(context)
        .groupBy { it.category }
        .map { (category, posts) -> ServiceSection(category, posts.distinctBy { it.title.substringBefore(',') }) }

    private fun sentAt(id: Int): Long {
        val daysAgo = if (id <= 20) 2 else if (id <= 42) 1 else 0
        return System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysAgo.toLong()) -
            TimeUnit.MINUTES.toMillis(2L * (CHAT_SIZE - id))
    }

    private fun <T> read(context: Context, file: String, parse: (JSONObject) -> T): List<T> {
        val array = JSONArray(context.assets.open(file).bufferedReader().use { it.readText() })
        return List(array.length()) { parse(array.getJSONObject(it)) }
    }
}
