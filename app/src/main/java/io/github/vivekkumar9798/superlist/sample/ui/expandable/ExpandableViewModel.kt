package io.github.vivekkumar9798.superlist.sample.ui.expandable

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import io.github.vivekkumar9798.superlist.compose.log.enableLogs
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.expansion.ExpansionState
import io.github.vivekkumar9798.superlist.sample.BuildConfig
import io.github.vivekkumar9798.superlist.sample.data.Category
import io.github.vivekkumar9798.superlist.sample.data.FakeContent
import io.github.vivekkumar9798.superlist.sample.data.ServiceSection

class ExpandableViewModel(application: Application) : AndroidViewModel(application) {
    val sections: List<ServiceSection> = FakeContent.sections(application)
    val expansion = ExpansionState(initiallyExpanded = setOf(Category.PLUMBING))
    val controller = SuperListController().apply {
        if (BuildConfig.DEBUG) enableLogs()
        showItems(isEmpty = sections.isEmpty())
    }

    fun expandAll() = expansion.expandAll(sections.map { it.category })
}
