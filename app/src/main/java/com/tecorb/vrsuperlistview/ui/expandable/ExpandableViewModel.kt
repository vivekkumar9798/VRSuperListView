package com.tecorb.vrsuperlistview.ui.expandable

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.tecorb.vrsuperlistview.BuildConfig
import com.tecorb.vrsuperlistview.data.Category
import com.tecorb.vrsuperlistview.data.FakeContent
import com.tecorb.vrsuperlistview.data.ServiceSection
import io.github.vivekkumar9798.superlist.compose.log.enableLogs
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.expansion.ExpansionState

class ExpandableViewModel(application: Application) : AndroidViewModel(application) {
    val sections: List<ServiceSection> = FakeContent.sections(application)
    val expansion = ExpansionState(initiallyExpanded = setOf(Category.PLUMBING))
    val controller = SuperListController().apply {
        if (BuildConfig.DEBUG) enableLogs()
        showItems(isEmpty = sections.isEmpty())
    }

    fun expandAll() = expansion.expandAll(sections.map { it.category })
}
