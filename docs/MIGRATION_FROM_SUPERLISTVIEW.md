# Moving from SuperListView

This is not a drop-in swap. `BaseAdapter` classes have to be converted, and loading is reported to a controller instead of to the view.


## Methods

| SuperListView | VRSuperListView |
|---|---|
| `setAdapter(ListAdapter)` | `setAdapter(RecyclerView.Adapter)`, then `controller.showItems(isEmpty)` |
| `getAdapter()` | Keep your own reference |
| `clear()` | `adapter.submitList(emptyList())` |
| `getList()` | `recyclerView` |
| `getSwipeToRefresh()` | `swipeRefreshLayout` |
| `setRefreshListener(listener)` | `setOnRefreshListener { }` |
| `setRefreshingColor(a, b, c, d)` | `swipeRefreshLayout.setColorSchemeResources(...)` |
| `setupMoreListener(listener, max)` | `loadMoreThreshold = max` and `setOnLoadMoreListener(Edge.BOTTOM) { }` |
| `setOnMoreListener(listener)` | `setOnLoadMoreListener(Edge.BOTTOM) { }` |
| `setNumberBeforeMoreIsCalled(max)` | `loadMoreThreshold = max` |
| `removeMoreListener()` | `controller.loadMoreSucceeded(Edge.BOTTOM, addedCount, endReached = true)` |
| `isLoadingMore()` | `controller.state.value.bottom == LoadMoreState.Loading` |
| `setLoadingMore(false)`, `hideMoreProgress()` | `controller.loadMoreSucceeded(...)` or `loadMoreFailed(...)` |
| `showMoreProgress()` | Automatic |
| `showProgress()`, `hideList()` | `controller.showLoading()` |
| `hideProgress()`, `showList()` | `controller.showItems(isEmpty)` |
| `setOnItemClickListener(listener)` | `setOnItemClickListener { position -> }` |
| `setOnScrollListener(listener)` | `recyclerView.addOnScrollListener(...)` |
| `setOnTouchListener(listener)` | `recyclerView.addOnItemTouchListener(...)` |
| `setupSwipeToDismiss(callbacks, autoRemove)` | `enableSwipeToDismiss(canDismiss, onDismiss)` |

`removeMoreListener()` was how apps marked the last page. Here the end resets after every refresh, so there is no listener to add again.

## Attributes

| SuperListView | VRSuperListView |
|---|---|
| `superlv__empty` | `vrsl_emptyLayout`, or `setEmptyView(view)` |
| `superlv__progress` | `vrsl_loadingLayout` |
| `superlv__moreProgress` | `vrsl_loadMoreLayout` |
| `superlv__listDivider` | `vrsl_divider` |
| `superlv__listDividerHeight` | `vrsl_dividerHeight` |
| `superlv__listClipToPadding` | `vrsl_clipToPadding`. The default is now true |
| `superlv__listPadding`, `Top`, `Bottom` | `vrsl_listPadding`, `Top`, `Bottom` |
| `superlv__listPaddingLeft`, `Right` | `vrsl_listPaddingStart`, `End` |
| `superlv__scrollbarStyle` | `vrsl_scrollbarStyle` |
| `superlv__listSelector` | A ripple on the row layout: `android:foreground="?attr/selectableItemBackground"` |
| `superlv_mainLayoutID` | None |
| `supergv__columns` | `vrsl_spanCount` |
| `supergv__horizontalSpacing`, `verticalSpacing` | `vrsl_horizontalSpacing`, `vrsl_verticalSpacing` |

## Adapter

Before:

```kotlin
class TicketAdapter(private val context: Context, private val tickets: List<Ticket>) : BaseAdapter() {
    override fun getCount() = tickets.size
    override fun getItem(position: Int) = tickets[position]
    override fun getItemId(position: Int) = position.toLong()
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_ticket, parent, false)
        view.findViewById<TextView>(R.id.title).text = tickets[position].title
        return view
    }
}
```

After:

```kotlin
val adapter = BindingListAdapter<Ticket, ItemTicketBinding>(
    idOf = { it.id },
    inflate = { inflater, parent, _ -> ItemTicketBinding.inflate(inflater, parent, false) },
    bind = { row, ticket -> row.title.text = ticket.title },
)
adapter.submitList(tickets)
```

Use a `data class` for the items and pass a new list each time. Changing the same list in place hides the change from the diff.
