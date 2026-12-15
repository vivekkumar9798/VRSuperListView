package com.tecorb.vrsuperlistview.data

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.tecorb.vrsuperlistview.R
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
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

data class Message(val id: Int, val text: String, val isMine: Boolean)

fun ItemAnimation.next(): ItemAnimation = ItemAnimation.entries[(ordinal + 1) % ItemAnimation.entries.size]

object FakeContent {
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
        Message(it.getInt("id"), it.getString("text"), it.getBoolean("mine"))
    }

    private fun <T> read(context: Context, file: String, parse: (JSONObject) -> T): List<T> {
        val array = JSONArray(context.assets.open(file).bufferedReader().use { it.readText() })
        return List(array.length()) { parse(array.getJSONObject(it)) }
    }
}
