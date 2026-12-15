package io.github.vivekkumar9798.superlist.view

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Parcelable
import android.util.AttributeSet
import android.util.Log
import android.util.SparseArray
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.content.withStyledAttributes
import androidx.core.os.BundleCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import io.github.vivekkumar9798.superlist.animation.ItemAnimation
import io.github.vivekkumar9798.superlist.controller.SuperListController
import io.github.vivekkumar9798.superlist.log.SuperListEvent
import io.github.vivekkumar9798.superlist.log.SuperListLogger
import io.github.vivekkumar9798.superlist.model.ContentState
import io.github.vivekkumar9798.superlist.model.Edge
import io.github.vivekkumar9798.superlist.model.LoadMoreState
import io.github.vivekkumar9798.superlist.model.SuperListState
import io.github.vivekkumar9798.superlist.paging.LoadMoreTrigger
import io.github.vivekkumar9798.superlist.style.DividerVisibility
import io.github.vivekkumar9798.superlist.view.accessibility.RowAction
import io.github.vivekkumar9798.superlist.view.accessibility.RowActionsDelegate
import io.github.vivekkumar9798.superlist.view.adapter.LoadMoreFooterAdapter
import io.github.vivekkumar9798.superlist.view.adapter.bindLoadMore
import io.github.vivekkumar9798.superlist.view.adapter.hasIndicator
import io.github.vivekkumar9798.superlist.view.animation.RowEntranceAnimator
import io.github.vivekkumar9798.superlist.view.animation.RowItemAnimator
import io.github.vivekkumar9798.superlist.view.databinding.VrslSuperListViewBinding
import io.github.vivekkumar9798.superlist.view.decoration.RowSpacingDecoration
import io.github.vivekkumar9798.superlist.view.expansion.ExpandableAdapter
import io.github.vivekkumar9798.superlist.view.header.StickyHeaderPresenter
import io.github.vivekkumar9798.superlist.view.reorder.DragToReorderCallback
import io.github.vivekkumar9798.superlist.view.state.EmptyContent
import io.github.vivekkumar9798.superlist.view.style.ItemStyle
import io.github.vivekkumar9798.superlist.view.style.ItemStyler
import io.github.vivekkumar9798.superlist.view.style.ItemTextStyle
import io.github.vivekkumar9798.superlist.view.swipe.SwipeToDismissCallback
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

public class VRSuperListView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ConstraintLayout(context, attrs, defStyleAttr) {

    private val binding = VrslSuperListViewBinding.inflate(LayoutInflater.from(context), this)

    public val recyclerView: RecyclerView get() = binding.vrslRecycler
    public val swipeRefreshLayout: SwipeRefreshLayout get() = binding.vrslRefresh

    private var loadingLayout = R.layout.vrsl_loading
    private var emptyLayout = R.layout.vrsl_empty
    private var errorLayout = R.layout.vrsl_error
    private var loadMoreLayout = R.layout.vrsl_load_more
    private var loadingView: View? = null
    private var emptyView: View? = null
    private var errorView: View? = null
    private var topLoadMoreView: View? = null
    private var stackFromEnd = false
    private val rowSpacing = RowSpacingDecoration(
        divider = null,
        dividerHeight = 0,
        horizontal = 0,
        vertical = 0,
        visibility = DividerVisibility.VISIBLE,
    )
    private val styler = ItemStyler(resources.displayMetrics.density)
    private var emptyContent = EmptyContent()
    private var ownEmptyView: View? = null
    private var emptyEnabled = true
    private val entrance = RowEntranceAnimator()

    private var dataAdapter: RecyclerView.Adapter<*>? = null
    private var refreshListener: (() -> Unit)? = null
    private var retryListener: (() -> Unit)? = null
    private var itemClickListener: ((Int) -> Unit)? = null
    private val loadMoreListeners = mutableMapOf<Edge, () -> Unit>()
    private var triggers = newTriggers(LoadMoreTrigger.DEFAULT_THRESHOLD)
    private val footer = LoadMoreFooterAdapter(
        layout = { loadMoreLayout },
        isHorizontal = { isHorizontal },
        onRetry = { retryLoadMore(Edge.BOTTOM) },
    )
    private var touchHelper: ItemTouchHelper? = null
    internal var swipeCallback: SwipeToDismissCallback? = null
        private set
    private var dragHelper: ItemTouchHelper? = null
    internal var dragCallback: DragToReorderCallback? = null
        private set
    private val snapHelper = LinearSnapHelper()
    private val stickyHeader = StickyHeaderPresenter(recyclerView, binding.vrslContent, styler, ::clickStickyHeader)
    internal val stickyHeaderView: View? get() = stickyHeader.view
    private var collecting: Job? = null
    private var checkPosted = false
    private var pendingPosition: Int? = null
    private var chosenClipToPadding: Boolean? = null
    private var hasScrollBar = true
    private val edgeCheck = Runnable {
        checkPosted = false
        checkEdges()
    }

    private val dataObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() = onDataChanged()

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) = refreshStickyHeader()

        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) {
            dragCallback?.onDataChanged()
            refreshStickyHeader()
        }

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            entrance.onInserted(positionStart, itemCount)
            onDataChanged()
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            entrance.onRemoved(positionStart, itemCount)
            onDataChanged()
        }
    }

    public var loadMoreThreshold: Int = LoadMoreTrigger.DEFAULT_THRESHOLD
        set(value) {
            require(value >= 0) { "loadMoreThreshold must not be negative" }
            field = value
            triggers.forEach { it.threshold = value }
            scheduleEdgeCheck()
        }

    public var controller: SuperListController = SuperListController()
        set(value) {
            if (logger != null && field !== value && field.logger === logger) field.logger = null
            field = value
            logger?.let { value.logger = it }
            triggers = newTriggers(loadMoreThreshold)
            render(value.state.value)
            if (isAttachedToWindow) collectState()
        }

    public var logger: SuperListLogger? = null
        set(value) {
            if (value != null || (field != null && controller.logger === field)) controller.logger = value
            field = value
        }

    public var spanCount: Int = 1
        set(value) {
            require(value >= 1) { "spanCount must be at least 1" }
            if (field == value) return
            field = value
            applyLayoutManager()
        }

    public var isHorizontal: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            applyLayoutManager()
        }

    public var isStaggered: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            applyLayoutManager()
        }

    public var isSnapEnabled: Boolean = false
        set(value) {
            field = value
            snapHelper.attachToRecyclerView(if (value) recyclerView else null)
        }

    public var itemAnimation: ItemAnimation
        get() = entrance.animation
        set(value) {
            entrance.animation = value
        }

    public var itemStyle: ItemStyle
        get() = styler.style
        set(value) {
            if (styler.style == value) return
            styler.style = value
            applyClipToPadding()
            recreateRows()
        }

    public val dividerVisibility: DividerVisibility get() = rowSpacing.visibility

    init {
        swipeRefreshLayout.isEnabled = false
        recyclerView.setHasFixedSize(true)
        recyclerView.itemAnimator = RowItemAnimator(entrance)
        swipeRefreshLayout.setOnChildScrollUpCallback { _, _ ->
            recyclerView.isVisible && recyclerView.canScrollVertically(-1)
        }
        swipeRefreshLayout.setOnRefreshListener {
            if (controller.beginRefresh()) {
                refreshListener?.invoke()
            } else {
                swipeRefreshLayout.isRefreshing = controller.state.value.isRefreshing
            }
        }
        recyclerView.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                bindClick(view)
                val position = recyclerView.getChildAdapterPosition(view)
                if (position !in 0 until dataCount()) return
                styler.apply(view)
                entrance.onAttached(view, position, recyclerView.scrollState != RecyclerView.SCROLL_STATE_IDLE)
            }

            override fun onChildViewDetachedFromWindow(view: View) = entrance.finish(view)
        })
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                scheduleEdgeCheck()
                updateStickyHeader()
            }
        })
        recyclerView.addOnItemTouchListener(stickyHeader)
        recyclerView.setAccessibilityDelegateCompat(RowActionsDelegate(recyclerView, ::rowActions))
        context.withStyledAttributes(attrs, R.styleable.VRSuperListView, defStyleAttr) {
            loadingLayout = getResourceId(R.styleable.VRSuperListView_vrsl_loadingLayout, loadingLayout)
            emptyLayout = getResourceId(R.styleable.VRSuperListView_vrsl_emptyLayout, emptyLayout)
            errorLayout = getResourceId(R.styleable.VRSuperListView_vrsl_errorLayout, errorLayout)
            loadMoreLayout = getResourceId(R.styleable.VRSuperListView_vrsl_loadMoreLayout, loadMoreLayout)
            loadMoreThreshold = getInt(R.styleable.VRSuperListView_vrsl_loadMoreThreshold, loadMoreThreshold)
            itemAnimation = ItemAnimation.entries[getInt(R.styleable.VRSuperListView_vrsl_itemAnimation, 0)]
            stackFromEnd = getBoolean(R.styleable.VRSuperListView_vrsl_stackFromEnd, false)
            spanCount = getInt(R.styleable.VRSuperListView_vrsl_spanCount, 1)
            isHorizontal = getInt(R.styleable.VRSuperListView_vrsl_orientation, 0) == 1
            isStaggered = getBoolean(R.styleable.VRSuperListView_vrsl_staggered, false)
            isSnapEnabled = getBoolean(R.styleable.VRSuperListView_vrsl_snap, false)

            val divider = getDrawable(R.styleable.VRSuperListView_vrsl_divider)
            val defaultHeight = divider?.intrinsicHeight?.coerceAtLeast(1) ?: 0
            rowSpacing.divider = divider?.mutate()
            rowSpacing.dividerHeight = size(R.styleable.VRSuperListView_vrsl_dividerHeight, defaultHeight)
            rowSpacing.horizontal = size(R.styleable.VRSuperListView_vrsl_horizontalSpacing, 0)
            rowSpacing.vertical = size(R.styleable.VRSuperListView_vrsl_verticalSpacing, 0)
            rowSpacing.visibility =
                DividerVisibility.entries[getInt(R.styleable.VRSuperListView_vrsl_dividerVisibility, 0)]
            recyclerView.addItemDecoration(rowSpacing)
            emptyContent = EmptyContent(
                title = getText(R.styleable.VRSuperListView_vrsl_emptyTitle),
                message = getText(R.styleable.VRSuperListView_vrsl_emptyMessage),
                icon = getResourceId(R.styleable.VRSuperListView_vrsl_emptyIcon, 0)
                    .takeIf { it != 0 }
                    ?.let { ContextCompat.getDrawable(context, it) },
            )

            val padding = size(R.styleable.VRSuperListView_vrsl_listPadding, 0)
            recyclerView.setPaddingRelative(
                size(R.styleable.VRSuperListView_vrsl_listPaddingStart, padding),
                size(R.styleable.VRSuperListView_vrsl_listPaddingTop, padding),
                size(R.styleable.VRSuperListView_vrsl_listPaddingEnd, padding),
                size(R.styleable.VRSuperListView_vrsl_listPaddingBottom, padding),
            )
            if (hasValue(R.styleable.VRSuperListView_vrsl_clipToPadding)) {
                chosenClipToPadding = getBoolean(R.styleable.VRSuperListView_vrsl_clipToPadding, true)
            }
            applyClipToPadding()
            recyclerView.scrollBarStyle =
                getInt(R.styleable.VRSuperListView_vrsl_scrollbarStyle, View.SCROLLBARS_INSIDE_OVERLAY)
            itemStyle = readItemStyle()
            if (!getBoolean(R.styleable.VRSuperListView_vrsl_showScrollBar, true)) hideScrollBar()
        }
        applyLayoutManager()
        render(controller.state.value)
    }

    public fun setAdapter(adapter: RecyclerView.Adapter<*>?) {
        dataAdapter?.unregisterAdapterDataObserver(dataObserver)
        (dataAdapter as? ExpandableAdapter<*, *, *, *>)?.onEvent = {}
        dataAdapter = adapter
        stickyHeader.adapter = adapter
        (adapter as? ExpandableAdapter<*, *, *, *>)?.onEvent = { controller.log(it) }
        if (adapter != null) {
            if (adapter.stateRestorationPolicy == RecyclerView.Adapter.StateRestorationPolicy.ALLOW) {
                adapter.stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
            }
            adapter.registerAdapterDataObserver(dataObserver)
        }
        val previous = recyclerView.adapter as? ConcatAdapter
        recyclerView.adapter = null
        previous?.adapters?.forEach(previous::removeAdapter)
        recyclerView.adapter = adapter?.let { ConcatAdapter(it, footer) }
    }

    public fun setOnRefreshListener(listener: (() -> Unit)?) {
        refreshListener = listener
        swipeRefreshLayout.isEnabled = listener != null
    }

    public fun setOnRetryListener(listener: (() -> Unit)?) {
        retryListener = listener
        errorView?.let(::bindRetry)
    }

    public fun setOnLoadMoreListener(edge: Edge, listener: (() -> Unit)?) {
        if (listener == null) loadMoreListeners.remove(edge) else loadMoreListeners[edge] = listener
        render(controller.state.value)
    }

    public fun setOnItemClickListener(listener: ((position: Int) -> Unit)?) {
        itemClickListener = listener
        recyclerView.children.forEach(::bindClick)
    }

    public fun setItemBackgroundColor(@ColorInt color: Int?) {
        itemStyle = itemStyle.copy(backgroundColor = color)
    }

    public fun setItemCornerRadius(radiusDp: Float) {
        itemStyle = itemStyle.copy(cornerRadiusDp = radiusDp)
    }

    public fun setItemStroke(@ColorInt color: Int?, widthDp: Float = 1f) {
        itemStyle = itemStyle.copy(strokeColor = color, strokeWidthDp = widthDp)
    }

    public fun setItemElevation(elevationDp: Float) {
        itemStyle = itemStyle.copy(elevationDp = elevationDp)
    }

    public fun setItemShadowColor(@ColorInt color: Int?) {
        itemStyle = itemStyle.copy(shadowColor = color)
    }

    public fun setItemTextColor(@ColorInt color: Int?, @IdRes vararg viewIds: Int): Unit =
        changeText(viewIds) { it.copy(color = color) }

    public fun setItemFont(font: Typeface?, @IdRes vararg viewIds: Int): Unit =
        changeText(viewIds) { it.copy(font = font) }

    public fun setItemTextSize(sizeSp: Float?, @IdRes vararg viewIds: Int): Unit =
        changeText(viewIds) { it.copy(sizeSp = sizeSp) }

    public fun setListClipToPadding(clip: Boolean) {
        chosenClipToPadding = clip
        applyClipToPadding()
    }

    public fun showScrollBar() {
        hasScrollBar = true
        applyScrollBar()
    }

    public fun hideScrollBar() {
        hasScrollBar = false
        applyScrollBar()
    }

    public fun clearItemStyle() {
        itemStyle = ItemStyle()
    }

    public fun setItemSpacing(horizontalDp: Float, verticalDp: Float): Unit = changeSpacing {
        horizontal = px(horizontalDp)
        vertical = px(verticalDp)
    }

    public fun setDivider(@ColorInt color: Int, heightDp: Float = 1f): Unit =
        setDivider(ColorDrawable(color), heightDp)

    public fun setDivider(drawable: Drawable?, heightDp: Float = 1f): Unit = changeSpacing {
        divider = drawable?.mutate()
        dividerHeight = if (drawable == null) 0 else px(heightDp)
    }

    public fun showDivider(): Unit = changeSpacing { visibility = DividerVisibility.VISIBLE }

    public fun hideDivider(): Unit = changeSpacing { visibility = DividerVisibility.INVISIBLE }

    public fun goneDivider(): Unit = changeSpacing { visibility = DividerVisibility.GONE }

    public fun setEmptyTitle(title: CharSequence): Unit = changeEmpty { it.copy(title = title) }

    public fun setEmptyMessage(message: CharSequence?): Unit = changeEmpty { it.copy(message = message) }

    public fun setEmptyIcon(@DrawableRes icon: Int): Unit =
        setEmptyIcon(ContextCompat.getDrawable(context, icon))

    public fun setEmptyIcon(icon: Drawable?): Unit = changeEmpty { it.copy(icon = icon) }

    public fun setEmptyButton(text: CharSequence?, onClick: (() -> Unit)?): Unit =
        changeEmpty { it.copy(buttonText = text, onButtonClick = onClick) }

    public fun setEmptyTextColor(@ColorInt color: Int): Unit = changeEmpty { it.copy(textColor = color) }

    public fun setEmptyFont(font: Typeface): Unit = changeEmpty { it.copy(font = font) }

    public fun setEmptyView(view: View?) {
        emptyView?.let(binding.vrslContent::removeView)
        emptyView = null
        ownEmptyView = view
        render(controller.state.value)
    }

    public fun showEmptyView() {
        emptyEnabled = true
        render(controller.state.value)
    }

    public fun hideEmptyView() {
        emptyEnabled = false
        render(controller.state.value)
    }

    public fun enableLogs(tag: String = "VRSuperList") {
        logger = SuperListLogger { Log.d(tag, it.toString()) }
    }

    public fun disableLogs() {
        logger = null
    }

    public fun enableSwipeToDismiss(
        canDismiss: (position: Int) -> Boolean = { true },
        onDismiss: (position: Int) -> Boolean,
    ) {
        disableSwipeToDismiss()
        val callback = SwipeToDismissCallback(::dataCount, ::isHorizontal, { !stickyHeader.isTouched }, canDismiss) { position ->
            val item = itemAt(position)
            onDismiss(position).also { controller.log(SuperListEvent.ItemDismissed(position, item, accepted = it)) }
        }
        swipeCallback = callback
        touchHelper = ItemTouchHelper(callback).also { it.attachToRecyclerView(recyclerView) }
    }

    public fun disableSwipeToDismiss() {
        touchHelper?.attachToRecyclerView(null)
        touchHelper = null
        swipeCallback = null
    }

    public fun enableDragToReorder(
        canDrag: (position: Int) -> Boolean = { true },
        onMove: (from: Int, to: Int) -> Boolean,
    ) {
        disableDragToReorder()
        val callback = DragToReorderCallback(::dataCount, ::dragDirections, { !stickyHeader.isTouched }, canDrag) { from, to ->
            onMove(from, to).also { if (it) controller.log(SuperListEvent.ItemMoved(from, to)) }
        }
        dragCallback = callback
        dragHelper = ItemTouchHelper(callback).also { it.attachToRecyclerView(recyclerView) }
    }

    public fun disableDragToReorder() {
        dragHelper?.attachToRecyclerView(null)
        dragHelper = null
        dragCallback = null
    }

    public fun setStickyHeader(isHeader: ((position: Int) -> Boolean)?) {
        stickyHeader.isHeader = isHeader
        stickyHeader.invalidate()
        updateStickyHeader()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val wrapsWidth = wraps(widthMeasureSpec, layoutParams?.width)
        val wrapsHeight = wraps(heightMeasureSpec, layoutParams?.height)
        recyclerView.setHasFixedSize(!wrapsWidth && !wrapsHeight)
        if (!wrapsWidth && !wrapsHeight) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        var width = 0
        var height = 0
        for (child in binding.vrslContent.children.filter { it.isVisible }) {
            val params = child.layoutParams as MarginLayoutParams
            val marginX = params.leftMargin + params.rightMargin
            val marginY = params.topMargin + params.bottomMargin
            child.measure(
                contentSpec(widthMeasureSpec, paddingLeft + paddingRight + marginX, params.width, wrapsWidth),
                contentSpec(heightMeasureSpec, paddingTop + paddingBottom + marginY, params.height, wrapsHeight),
            )
            width = maxOf(width, child.measuredWidth + marginX)
            height = maxOf(height, child.measuredHeight + marginY)
        }
        super.onMeasure(
            if (wrapsWidth) exactly(width + paddingLeft + paddingRight, minWidth, widthMeasureSpec) else widthMeasureSpec,
            if (wrapsHeight) exactly(height + paddingTop + paddingBottom, minHeight, heightMeasureSpec) else heightMeasureSpec,
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        collectState()
    }

    override fun onDetachedFromWindow() {
        collecting?.cancel()
        collecting = null
        super.onDetachedFromWindow()
    }

    override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>): Unit = dispatchFreezeSelfOnly(container)

    override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>): Unit = dispatchThawSelfOnly(container)

    override fun onSaveInstanceState(): Parcelable {
        val children = SparseArray<Parcelable>()
        swipeRefreshLayout.saveHierarchyState(children)
        return Bundle().apply {
            putParcelable(KEY_SELF, super.onSaveInstanceState())
            putSparseParcelableArray(KEY_CHILDREN, children)
        }
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is Bundle) {
            super.onRestoreInstanceState(state)
            return
        }
        state.classLoader = RecyclerView::class.java.classLoader
        super.onRestoreInstanceState(BundleCompat.getParcelable(state, KEY_SELF, Parcelable::class.java))
        BundleCompat.getSparseParcelableArray(state, KEY_CHILDREN, Parcelable::class.java)
            ?.let(swipeRefreshLayout::restoreHierarchyState)
    }

    private fun wraps(spec: Int, size: Int?): Boolean = when (MeasureSpec.getMode(spec)) {
        MeasureSpec.UNSPECIFIED -> true
        MeasureSpec.AT_MOST -> size == ViewGroup.LayoutParams.WRAP_CONTENT
        else -> false
    }

    private fun contentSpec(spec: Int, used: Int, size: Int, wraps: Boolean): Int {
        if (MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED && size <= 0) {
            return MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        }
        val fills = size == LayoutParams.MATCH_CONSTRAINT || size == ViewGroup.LayoutParams.MATCH_PARENT
        val wanted = when {
            !fills -> size
            wraps -> ViewGroup.LayoutParams.WRAP_CONTENT
            else -> ViewGroup.LayoutParams.MATCH_PARENT
        }
        return getChildMeasureSpec(spec, used, wanted)
    }

    private fun exactly(content: Int, minimum: Int, spec: Int): Int {
        val size = maxOf(content, minimum)
        val limit = if (MeasureSpec.getMode(spec) == MeasureSpec.AT_MOST) MeasureSpec.getSize(spec) else size
        return MeasureSpec.makeMeasureSpec(minOf(size, limit), MeasureSpec.EXACTLY)
    }

    private fun collectState() {
        collecting?.cancel()
        val source = controller.state
        collecting = CoroutineScope(Dispatchers.Main.immediate).launch { source.collect(::render) }
    }

    private fun render(state: SuperListState) {
        val content = state.content
        if (content == ContentState.Loading) entrance.reset()
        recyclerView.isVisible = content == ContentState.Content
        loadingView = show(loadingView, loadingLayout, content == ContentState.Loading)
        emptyView = show(emptyView, emptyLayout, content == ContentState.Empty && emptyEnabled, ownEmptyView) {
            emptyContent.bindTo(it, previous = null)
        }
        errorView = show(errorView, errorLayout, content is ContentState.Error, onCreate = ::bindRetry)
        if (swipeRefreshLayout.isRefreshing != state.isRefreshing) {
            swipeRefreshLayout.isRefreshing = state.isRefreshing
        }
        renderLoadMore(state)
        scheduleEdgeCheck()
        refreshStickyHeader()
    }

    private fun renderLoadMore(state: SuperListState) {
        footer.state = if (Edge.BOTTOM in loadMoreListeners) state.bottom else LoadMoreState.Idle
        renderTopLoadMore(state)
    }

    private fun renderTopLoadMore(state: SuperListState) {
        val showTop = Edge.TOP in loadMoreListeners &&
            state.content == ContentState.Content &&
            state.top.hasIndicator &&
            visiblePositions()?.first == 0
        topLoadMoreView = show(topLoadMoreView, loadMoreLayout, showTop) { view ->
            view.updateLayoutParams<LayoutParams> {
                bottomToBottom = LayoutParams.UNSET
                topMargin = recyclerView.paddingTop
                if (isHorizontal) {
                    width = LayoutParams.WRAP_CONTENT
                    endToEnd = LayoutParams.UNSET
                }
            }
        }
        if (showTop) topLoadMoreView?.let { bindLoadMore(it, state.top) { retryLoadMore(Edge.TOP) } }
    }

    private fun scheduleEdgeCheck() {
        if (checkPosted || loadMoreListeners.isEmpty()) return
        checkPosted = true
        post(edgeCheck)
    }

    private fun checkEdges() {
        if (recyclerView.isLayoutRequested || recyclerView.hasPendingAdapterUpdates()) return
        val total = dataCount()
        val visible = visiblePositions() ?: return
        val first = visible.first.coerceAtMost(total - 1)
        val last = visible.last.coerceAtMost(total - 1)
        renderTopLoadMore(controller.state.value)
        val generation = controller.state.value.generation
        for (trigger in triggers) {
            val listener = loadMoreListeners[trigger.edge] ?: continue
            if (trigger.shouldLoad(first, last, total, generation) && controller.tryLoadMore(trigger.edge)) {
                trigger.onFired(total, generation)
                listener()
            }
        }
    }

    private fun retryLoadMore(edge: Edge) {
        if (controller.retryLoadMore(edge)) loadMoreListeners[edge]?.invoke()
    }

    private fun newTriggers(threshold: Int) = Edge.entries.map { LoadMoreTrigger(it, threshold) }

    private fun show(
        current: View?,
        layout: Int,
        visible: Boolean,
        own: View? = null,
        onCreate: (View) -> Unit = {},
    ): View? {
        if (current == null && !visible) return null
        val view = current ?: (own ?: inflate(layout)).also {
            binding.vrslContent.addView(it)
            it.updateLayoutParams<LayoutParams> { fillParent() }
            onCreate(it)
        }
        view.isVisible = visible
        return view
    }

    private fun changeText(viewIds: IntArray, change: (ItemTextStyle) -> ItemTextStyle) {
        itemStyle = if (viewIds.isEmpty()) {
            itemStyle.copy(text = change(itemStyle.text))
        } else {
            val changed = viewIds.associateWith { change(itemStyle.textById[it] ?: ItemTextStyle()) }
            itemStyle.copy(textById = itemStyle.textById + changed)
        }
    }

    private fun changeSpacing(change: RowSpacingDecoration.() -> Unit) {
        rowSpacing.change()
        recyclerView.invalidateItemDecorations()
    }

    private fun changeEmpty(change: (EmptyContent) -> EmptyContent) {
        val previous = emptyContent
        emptyContent = change(previous)
        emptyView?.let { emptyContent.bindTo(it, previous) }
    }

    private fun recreateRows() {
        val adapter = recyclerView.adapter ?: return
        val position = recyclerView.layoutManager?.onSaveInstanceState()
        recyclerView.adapter = adapter
        recyclerView.recycledViewPool.clear()
        stickyHeader.recreate()
        recyclerView.layoutManager?.onRestoreInstanceState(position)
    }

    private fun px(dp: Float): Int = (dp * resources.displayMetrics.density).roundToInt()

    private fun inflate(layout: Int): View =
        LayoutInflater.from(context).inflate(layout, binding.vrslContent, false)

    private fun bindRetry(error: View) {
        val button = error.findViewById<View>(R.id.vrsl_retry)
        button?.isVisible = retryListener != null
        val target = button ?: error
        target.setOnClickListener {
            retryListener?.takeIf { controller.state.value.content is ContentState.Error }?.let { listener ->
                controller.showLoading()
                listener()
            }
        }
        target.isClickable = retryListener != null
    }

    private fun bindClick(row: View) {
        if (dataAdapter is ExpandableAdapter<*, *, *, *>) return
        if (recyclerView.getChildAdapterPosition(row) !in 0 until dataCount()) return
        if (itemClickListener == null) {
            if (row.getTag(R.id.vrsl_click) == null) return
            row.setTag(R.id.vrsl_click, null)
            row.setOnClickListener(null)
            row.isClickable = false
            return
        }
        row.setTag(R.id.vrsl_click, true)
        row.setOnClickListener {
            val position = recyclerView.getChildAdapterPosition(it)
            if (position in 0 until dataCount()) onItemClick(position)
        }
    }

    private fun onDataChanged() {
        dragCallback?.onDataChanged()
        controller.itemsChanged(isEmpty = dataCount() == 0)
        refreshStickyHeader()
        if (rowSpacing.hasRowGap) recyclerView.invalidateItemDecorations()
    }

    private fun fillsWidth(position: Int): Boolean =
        position >= dataCount() || (dataAdapter as? ExpandableAdapter<*, *, *, *>)?.isGroup(position) == true

    private fun dataCount(): Int = dataAdapter?.itemCount ?: 0

    private fun visiblePositions(): IntRange? = when (val manager = recyclerView.layoutManager) {
        is LinearLayoutManager -> manager.findFirstVisibleItemPosition()..manager.findLastVisibleItemPosition()
        is StaggeredGridLayoutManager -> {
            val first = manager.findFirstVisibleItemPositions(null).filter { it >= 0 }.minOrNull() ?: -1
            val last = manager.findLastVisibleItemPositions(null).max()
            first..last
        }
        else -> null
    }

    private fun dragDirections(): Int {
        val vertical = ItemTouchHelper.UP or ItemTouchHelper.DOWN
        val horizontal = ItemTouchHelper.START or ItemTouchHelper.END
        return when {
            spanCount > 1 -> vertical or horizontal
            isHorizontal -> horizontal
            else -> vertical
        }
    }

    private fun refreshStickyHeader() {
        if (stickyHeader.isHeader == null) return
        stickyHeader.invalidate()
        post(::updateStickyHeader)
    }

    private fun updateStickyHeader() {
        when {
            isInLayout || recyclerView.isInLayout -> if (stickyHeader.isHeader != null) post(::updateStickyHeader)
            isHorizontal || !recyclerView.isVisible -> stickyHeader.hide()
            else -> stickyHeader.update()
        }
    }

    private fun clickStickyHeader(position: Int) {
        when (val adapter = dataAdapter) {
            is ExpandableAdapter<*, *, *, *> -> adapter.click(position)
            else -> onItemClick(position)
        }
    }

    private fun onItemClick(position: Int) {
        val listener = itemClickListener ?: return
        controller.log(SuperListEvent.ItemClicked(position, itemAt(position)))
        listener(position)
    }

    private fun itemAt(position: Int): Any? = when (val adapter = dataAdapter) {
        is ListAdapter<*, *> -> adapter.currentList.getOrNull(position)
        is ExpandableAdapter<*, *, *, *> -> adapter.childAt(position) ?: adapter.groupAt(position)
        else -> null
    }

    private fun onLayoutFinished() {
        entrance.onPassFinished()
        if (recyclerView.childCount > 0) pendingPosition = null
        scheduleEdgeCheck()
    }

    private fun applyScrollBar() {
        recyclerView.isVerticalScrollBarEnabled = hasScrollBar && !isHorizontal
        recyclerView.isHorizontalScrollBarEnabled = hasScrollBar && isHorizontal
    }

    private fun applyClipToPadding() {
        recyclerView.clipToPadding = chosenClipToPadding ?: ((itemStyle.elevationDp ?: 0f) <= 0f)
    }

    private fun rowActions(position: Int): List<RowAction> {
        val rows = 0 until dataCount()
        if (position !in rows) return emptyList()
        val isList = spanCount == 1 && !isHorizontal
        return buildList {
            swipeCallback?.takeIf { it.canDismiss(position) }?.let { swipe ->
                add(RowAction(R.id.vrsl_action_remove, context.getString(R.string.vrsl_remove)) { swipe.onDismiss(position) })
            }
            dragCallback?.takeIf { it.canDrag(position) }?.let { drag ->
                fun addMove(id: Int, label: Int, targets: IntProgression) {
                    val to = targets.firstOrNull(drag.canDrag) ?: return
                    add(RowAction(id, context.getString(label)) { drag.moveRow(position, to) })
                }
                val back = if (isList) R.string.vrsl_move_up else R.string.vrsl_move_back
                val forward = if (isList) R.string.vrsl_move_down else R.string.vrsl_move_forward
                addMove(R.id.vrsl_action_back, back, position - 1 downTo 0)
                addMove(R.id.vrsl_action_forward, forward, position + 1..rows.last)
            }
        }
    }

    private fun applyLayoutManager() {
        applyScrollBar()
        val position = visiblePositions()?.first?.takeIf { it >= 0 } ?: pendingPosition
        pendingPosition = position
        val orientation = if (isHorizontal) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL
        recyclerView.layoutManager = when {
            isStaggered -> StaggeredLayout(spanCount, orientation)
            spanCount > 1 -> GridLayout(spanCount, orientation)
            else -> ListLayout(orientation).also { it.stackFromEnd = stackFromEnd }
        }
        recyclerView.recycledViewPool.clear()
        if (position != null) recyclerView.scrollToPosition(position)
    }

    private fun TypedArray.readItemStyle(): ItemStyle {
        fun color(index: Int) = if (hasValue(index)) getColor(index, 0) else null
        fun dp(index: Int) =
            if (hasValue(index)) getDimension(index, 0f) / resources.displayMetrics.density else null
        val font = getResourceId(R.styleable.VRSuperListView_vrsl_itemFont, 0)
        return ItemStyle(
            backgroundColor = color(R.styleable.VRSuperListView_vrsl_itemBackgroundColor),
            cornerRadiusDp = dp(R.styleable.VRSuperListView_vrsl_itemCornerRadius),
            strokeColor = color(R.styleable.VRSuperListView_vrsl_itemStrokeColor),
            strokeWidthDp = dp(R.styleable.VRSuperListView_vrsl_itemStrokeWidth) ?: 1f,
            elevationDp = dp(R.styleable.VRSuperListView_vrsl_itemElevation),
            shadowColor = color(R.styleable.VRSuperListView_vrsl_itemShadowColor),
            text = ItemTextStyle(
                color = color(R.styleable.VRSuperListView_vrsl_itemTextColor),
                font = if (font == 0) null else ResourcesCompat.getFont(context, font),
            ),
        )
    }

    private fun TypedArray.size(index: Int, default: Int) = getDimensionPixelSize(index, default)

    private fun LayoutParams.fillParent() {
        if (width == ViewGroup.LayoutParams.MATCH_PARENT) width = LayoutParams.MATCH_CONSTRAINT
        if (height == ViewGroup.LayoutParams.MATCH_PARENT) height = LayoutParams.MATCH_CONSTRAINT
        startToStart = LayoutParams.PARENT_ID
        endToEnd = LayoutParams.PARENT_ID
        topToTop = LayoutParams.PARENT_ID
        bottomToBottom = LayoutParams.PARENT_ID
    }

    private inner class ListLayout(direction: Int) : LinearLayoutManager(context, direction, false) {
        override fun onLayoutCompleted(state: RecyclerView.State?) {
            super.onLayoutCompleted(state)
            onLayoutFinished()
        }
    }

    private inner class GridLayout(columns: Int, direction: Int) :
        GridLayoutManager(context, columns, direction, false) {
        init {
            spanSizeLookup = object : SpanSizeLookup() {
                override fun getSpanSize(position: Int) = if (fillsWidth(position)) spanCount else 1
            }
            spanSizeLookup.isSpanIndexCacheEnabled = true
            spanSizeLookup.isSpanGroupIndexCacheEnabled = true
        }

        override fun onLayoutCompleted(state: RecyclerView.State?) {
            super.onLayoutCompleted(state)
            onLayoutFinished()
        }
    }

    private inner class StaggeredLayout(columns: Int, direction: Int) :
        StaggeredGridLayoutManager(columns, direction) {
        override fun onLayoutCompleted(state: RecyclerView.State?) {
            super.onLayoutCompleted(state)
            onLayoutFinished()
        }
    }

    private companion object {
        const val KEY_SELF = "self"
        const val KEY_CHILDREN = "children"
    }
}
