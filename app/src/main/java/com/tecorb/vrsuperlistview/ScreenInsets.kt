package com.tecorb.vrsuperlistview

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import io.github.vivekkumar9798.superlist.view.VRSuperListView

fun applyScreenInsets(root: View, toolbar: View, list: VRSuperListView) {
    val toolbarHeight = toolbar.minimumHeight
    val listBottom = list.recyclerView.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        view.updatePadding(left = bars.left, right = bars.right)
        toolbar.minimumHeight = toolbarHeight + bars.top
        toolbar.updatePadding(top = bars.top)
        list.recyclerView.updatePadding(bottom = listBottom + bars.bottom)
        insets
    }
}
