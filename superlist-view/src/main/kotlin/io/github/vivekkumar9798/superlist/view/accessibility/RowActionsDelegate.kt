package io.github.vivekkumar9798.superlist.view.accessibility

import android.os.Bundle
import android.view.View
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerViewAccessibilityDelegate

internal class RowAction(val id: Int, val label: String, val run: () -> Unit)

internal class RowActionsDelegate(
    private val list: RecyclerView,
    private val actionsAt: (position: Int) -> List<RowAction>,
) : RecyclerViewAccessibilityDelegate(list) {

    private val rows: ItemDelegate? = object : ItemDelegate(this) {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            for (action in actionsAt(list.getChildAdapterPosition(host))) {
                info.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat(action.id, action.label))
            }
        }

        override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
            val own = actionsAt(list.getChildAdapterPosition(host)).firstOrNull { it.id == action }
            own?.run?.invoke()
            return own != null || super.performAccessibilityAction(host, action, args)
        }
    }

    override fun getItemDelegate(): AccessibilityDelegateCompat = rows ?: ItemDelegate(this)
}
