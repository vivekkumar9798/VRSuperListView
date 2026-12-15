package io.github.vivekkumar9798.superlist.sample.ui.showcase

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.sample.R
import io.github.vivekkumar9798.superlist.sample.data.FakeContent
import io.github.vivekkumar9798.superlist.sample.data.Post
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class ShowcaseMode(@param:StringRes val label: Int) {
    CAROUSEL(R.string.carousel),
    STAGGERED(R.string.staggered),
    STICKY(R.string.sticky),
    REORDER(R.string.reorder),
}

sealed interface ShowcaseRow {
    val id: String

    data class Header(val title: String) : ShowcaseRow {
        override val id = title
    }

    data class Service(val post: Post) : ShowcaseRow {
        override val id = post.id.toString()
    }
}

data class Showcase(val mode: ShowcaseMode, val rows: List<ShowcaseRow>)

class ShowcaseViewModel(application: Application) : AndroidViewModel(application) {
    val controller = SuperListController().apply { showItems(isEmpty = false) }
    private val sections = FakeContent.sections(application)
    private val grouped = sections.flatMap { section ->
        listOf(ShowcaseRow.Header(section.title)) + section.services.map { ShowcaseRow.Service(it) }
    }
    private val mode = MutableStateFlow(ShowcaseMode.CAROUSEL)
    private val services = MutableStateFlow(FakeContent.posts(application).take(40).map { ShowcaseRow.Service(it) })

    val showcase: StateFlow<Showcase> = combine(mode, services) { mode, services ->
        Showcase(mode, if (mode == ShowcaseMode.STICKY) grouped else services)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Showcase(mode.value, services.value))

    fun show(next: ShowcaseMode) {
        mode.value = next
    }

    fun move(from: Int, to: Int) = services.update { it.toMutableList().apply { add(to, removeAt(from)) } }
}

fun Post.longBody(): String = if (id % 3 == 0) "$body $title. $body" else body
