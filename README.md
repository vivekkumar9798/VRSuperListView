# VRSuperListView

A list library for Android with one state model and two native UIs: `VRSuperListView` for XML screens and the `VRSuperList` family for Jetpack Compose. It is a from-scratch replacement for SuperListView.

| List, swipe, refresh | Grid, load more | Expandable |
| --- | --- | --- |
| <img src="docs/gifs/list.gif" alt="Scrolling a list, deleting a row by swipe, pull to refresh" width="220" /> | <img src="docs/gifs/grid.gif" alt="Scrolling a two column grid" width="220" /> | <img src="docs/gifs/expandable.gif" alt="Opening and closing groups" width="220" /> |

| Chat | Carousel, staggered, sticky headers | Drag to reorder |
| --- | --- | --- |
| <img src="docs/gifs/chat.gif" alt="Scrolling a chat and sending a message" width="220" /> | <img src="docs/gifs/types.gif" alt="Carousel, staggered grid and sticky headers" width="220" /> | <img src="docs/gifs/reorder.gif" alt="Holding and dragging rows" width="220" /> |

## What it does

- List, grid, staggered grid, horizontal list and expandable list
- Sticky headers and drag to reorder
- Card look from code or XML: background, corners, shadow, border, font, text color
- Divider you can show, hide or remove
- Empty state with icon, title, message and button
- Loading, content, empty and error states, with retry
- Pull to refresh
- Load more at the bottom and at the top, for feeds and chat
- Pages load well before the user reaches the end, so fast scrolling rarely meets a loader
- Swipe to dismiss
- Only changed rows are updated
- Entry animations: fade, slide up, slide from the side, pop and flip

Works from Android 7 (API 24). The published artifacts can be used by apps on Kotlin 2.1 and compileSdk 36.

## Install

```kotlin
repositories { maven("https://jitpack.io") }

dependencies {
    implementation("com.github.vivekkumar9798.VRSuperListView:VRSuperListView:1.0.0")
    implementation("com.github.vivekkumar9798.VRSuperListView:VRSuperListView-compose:1.0.0")
}
```

Use the first for XML, the second for Compose, or both. Each brings in `VRSuperListView-core`.

## How it works

The app owns the items. A `SuperListController` owns everything else: what the screen shows, whether it is refreshing, and what each edge is doing. Keep the controller in a ViewModel and tell it how each load went.

```kotlin
class FeedViewModel(private val api: FeedApi) : ViewModel() {
    val controller = SuperListController()
    val posts = MutableStateFlow<List<Post>>(emptyList())
    private var page = 1
    private var loading: Job? = null

    init { loadFirstPage() }

    fun loadFirstPage() {
        loading?.cancel()
        loading = viewModelScope.launch {
            try {
                val first = api.posts(page = 1)
                page = 1
                posts.value = first
                controller.showItems(isEmpty = first.isEmpty())
            } catch (e: IOException) {
                controller.showError(e)
            }
        }
    }

    fun loadNextPage() {
        loading?.cancel()
        loading = viewModelScope.launch {
            try {
                val next = api.posts(page = page + 1)
                page++
                posts.update { it + next }
                controller.loadMoreSucceeded(Edge.BOTTOM, addedCount = next.size)
            } catch (e: IOException) {
                controller.loadMoreFailed(Edge.BOTTOM, e)
            }
        }
    }
}
```

| Call | When |
|---|---|
| `showLoading()` | Show the full-size loader again |
| `showItems(isEmpty)` | A first load or refresh worked |
| `showError(cause)` | A first load or refresh failed. Rows already on screen stay |
| `loadMoreSucceeded(edge, addedCount)` | A page arrived. Adding 0 items means the end was reached |
| `loadMoreSucceeded(edge, addedCount, endReached)` | As above, when the server tells you if there is more |
| `loadMoreFailed(edge, cause)` | A page failed. The list offers a retry |

## XML

```xml
<io.github.vivekkumar9798.superlist.view.VRSuperListView
    android:id="@+id/list"
    android:layout_width="0dp"
    android:layout_height="0dp"
    app:layout_constraintBottom_toBottomOf="parent"
    app:layout_constraintEnd_toEndOf="parent"
    app:layout_constraintStart_toStartOf="parent"
    app:layout_constraintTop_toTopOf="parent" />
```

```kotlin
private val adapter = BindingListAdapter<Post, ItemPostBinding>(
    idOf = { it.id },
    inflate = { inflater, parent, _ -> ItemPostBinding.inflate(inflater, parent, false) },
    bind = { row, post -> row.title.text = post.title },
)

with(binding.list) {
    controller = viewModel.controller
    setAdapter(adapter)
    setOnRefreshListener { viewModel.loadFirstPage() }
    setOnRetryListener { viewModel.loadFirstPage() }
    setOnLoadMoreListener(Edge.BOTTOM) { viewModel.loadNextPage() }
    setOnItemClickListener { position -> open(adapter.currentList[position]) }
    enableSwipeToDismiss { position ->
        viewModel.delete(adapter.currentList[position])
        true
    }
}

lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.posts.collect(adapter::submitList) }
}
```

Any `RecyclerView.Adapter` works. Give the view an `android:id` so it can restore its scroll position.

For several row types, set `typeOf` and use `ViewBinding` as the binding type:

```kotlin
BindingListAdapter<Message, ViewBinding>(
    idOf = { it.id },
    typeOf = { if (it.isMine) 1 else 0 },
    inflate = { inflater, parent, type ->
        if (type == 1) ItemChatRightBinding.inflate(inflater, parent, false)
        else ItemChatLeftBinding.inflate(inflater, parent, false)
    },
    bind = { row, message ->
        when (row) {
            is ItemChatRightBinding -> row.message.text = message.text
            is ItemChatLeftBinding -> row.message.text = message.text
        }
    },
)
```

### Attributes

| Attribute | Meaning | Default |
|---|---|---|
| `vrsl_spanCount` | Columns. 1 is a list | 1 |
| `vrsl_orientation` | `vertical`, `horizontal` | vertical |
| `vrsl_staggered` | Rows of uneven height, with `vrsl_spanCount` columns | false |
| `vrsl_snap` | Stop with an item in the center | false |
| `vrsl_stackFromEnd` | Start at the last row. Lists only | false |
| `vrsl_loadMoreThreshold` | Load more when this many rows or fewer are unseen. About two pages feels seamless | 30 |
| `vrsl_itemAnimation` | `none`, `fade`, `slideUp`, `slideSide`, `pop`, `flip` | none |
| `vrsl_loadingLayout`, `vrsl_emptyLayout` | Replace the loading and empty layouts | built in |
| `vrsl_errorLayout` | Replace the error layout. Give the retry button `@id/vrsl_retry` | built in |
| `vrsl_loadMoreLayout` | Replace the page loader. Use `@id/vrsl_progress` and `@id/vrsl_retry` | built in |
| `vrsl_divider`, `vrsl_dividerHeight` | Line between rows. Lists only | none |
| `vrsl_dividerVisibility` | `visible`, `invisible` (keeps its space), `gone` | visible |
| `vrsl_itemBackgroundColor`, `vrsl_itemCornerRadius` | Background of each row | from the row layout |
| `vrsl_itemElevation`, `vrsl_itemShadowColor` | Shadow of each row. The color needs Android 9 | from the row layout |
| `vrsl_itemStrokeColor`, `vrsl_itemStrokeWidth` | Border of each row | none |
| `vrsl_itemTextColor`, `vrsl_itemFont` | Text of each row | from the row layout |
| `vrsl_emptyIcon`, `vrsl_emptyTitle`, `vrsl_emptyMessage` | Content of the built-in empty view | a short text |
| `vrsl_showScrollBar` | Show the bar at the side while scrolling | true |
| `vrsl_horizontalSpacing`, `vrsl_verticalSpacing` | Gaps between items | 0 |
| `vrsl_listPadding`, and `Top`, `Bottom`, `Start`, `End` | Padding of the list | 0 |
| `vrsl_clipToPadding` | Clip rows at the padding | true, or false when rows have a shadow |
| `vrsl_scrollbarStyle` | `insideOverlay`, `insideInset`, `outsideOverlay`, `outsideInset` | `insideOverlay` |

`recyclerView` and `swipeRefreshLayout` are available for anything else.

## Compose

```kotlin
val posts by viewModel.posts.collectAsStateWithLifecycle()

VRSuperList(
    items = posts,
    key = { it.id },
    controller = viewModel.controller,
    onRefresh = viewModel::loadFirstPage,
    onRetry = viewModel::loadFirstPage,
    onLoadMoreBottom = viewModel::loadNextPage,
    divider = { HorizontalDivider() },
) { _, post ->
    SwipeToDismissItem(
        onDismiss = {
            viewModel.delete(post)
            true
        },
    ) { PostRow(post) }
}
```

`VRSuperGrid` is the same with `columns = GridCells.Fixed(2)`. Replace the `loading`, `empty`, `error` and `loadMore` slots to change how the states look.

Keys must be types that fit in a `Bundle`, such as `Int`, `Long` or `String`. If two items share a key, the first one is shown.

## Types of list

| Type | XML | Compose |
|---|---|---|
| List | default | `VRSuperList` |
| Grid | `spanCount = 2` | `VRSuperGrid` |
| Staggered grid | `isStaggered = true`, `spanCount = 2` | `VRSuperStaggeredGrid` |
| Horizontal, carousel | `isHorizontal = true`, `isSnapEnabled = true` | `VRSuperRow(snap = true)` |
| Expandable | `ExpandableAdapter` | `VRExpandableList` |
| Chat | `vrsl_stackFromEnd`, `Edge.TOP` | `stackFromEnd`, `onLoadMoreTop` |
| Sticky headers | `setStickyHeader { position -> isHeader }` | `isStickyHeader = { item -> isHeader }` |
| Drag to reorder | `enableDragToReorder { from, to -> true }` | `onMove = { from, to -> }` |

Paging, states, styling and animations work the same in all of them.

- Give a horizontal list a fixed height. Its gaps come from `vrsl_horizontalSpacing`, and it has no divider.
- Give sticky headers a background, because rows pass behind them. They work in vertical lists.
- To keep some rows in place, pass `canDrag`. In Compose, sticky headers stay in place by default.
- If a key repeats, Compose shows the row once. The index you get in `itemContent` and `onMove` is still the index in your own list.
- Dragging starts with a long press. Move the item in your own list inside the callback, then submit the new list:

```kotlin
fun move(from: Int, to: Int) = items.update { it.toMutableList().apply { add(to, removeAt(from)) } }
```

## Look of the rows

XML, on `VRSuperListView`. Sizes are in dp, text in sp.

| Method | Effect |
|---|---|
| `setItemBackgroundColor(color)` | Background. `setBackgroundColor` on the view itself sets the color behind the rows |
| `setItemCornerRadius(dp)`, `setItemStroke(color, dp)` | Corners and border |
| `setItemElevation(dp)`, `setItemShadowColor(color)` | Shadow. Leave room for it with `vrsl_listPadding` and spacing |
| `setItemTextColor(color, ids)`, `setItemFont(font, ids)`, `setItemTextSize(sp, ids)` | Text. Pass view ids to change only those views, or none to change every text |
| `setItemSpacing(horizontal, vertical)` | Gaps |
| `itemAnimation` | Entry animation |
| `itemStyle` | All of the look as one value, to share between lists |
| `clearItemStyle()` | Back to the look in the row layout |
| `setDivider(color, dp)` | Line between rows |
| `showDivider()`, `hideDivider()`, `goneDivider()` | Draw it, keep only its space, or remove both |
| `showScrollBar()`, `hideScrollBar()` | The bar at the side, or at the bottom of a horizontal list |
| `setListClipToPadding(clip)` | Clip rows at the padding. Your choice is kept when the shadow changes |

```kotlin
list.setItemBackgroundColor(Color.WHITE)
list.setItemCornerRadius(16f)
list.setItemElevation(4f)
list.setItemTextColor(Color.BLACK, R.id.title)
list.goneDivider()
```

Compose: wrap the row in a card, and pass `dividerVisibility` to the list.

```kotlin
SuperListCard(
    style = SuperListCardStyle(
        containerColor = Color.White,
        elevation = 4.dp,
        fontFamily = FontFamily.Serif,
    ),
) { PostRow(post) }
```

A color or font set directly on a `Text` wins over the card.

## Empty view

| Method | Effect |
|---|---|
| `setEmptyTitle`, `setEmptyMessage`, `setEmptyIcon` | Content |
| `setEmptyButton(text) { }` | Button. Pass `null` for both to remove it |
| `setEmptyTextColor`, `setEmptyFont` | Look |
| `setEmptyView(view)` | Use your own view. `null` brings the built-in one back |
| `hideEmptyView()`, `showEmptyView()` | Turn it off or on. It only ever appears when there are no rows |

A custom `vrsl_emptyLayout` works with the same methods if it uses the ids `vrsl_empty_icon`, `vrsl_empty_title`, `vrsl_empty_message` and `vrsl_empty_button`.

In Compose, pass `empty = { SuperListDefaults.Empty(text, message = ..., icon = ..., buttonText = ..., onButtonClick = ...) }` or any composable.

## Expandable list

Keep an `ExpansionState` in the ViewModel. It knows which groups are open, so they stay open after rotation and refresh. `ExpansionState(singleExpand = true)` allows one open group at a time.

```kotlin
val adapter = ExpandableAdapter<Section, Service, ItemGroupBinding, ItemChildBinding>(
    expansion = viewModel.expansion,
    groupId = { it.id },
    childrenOf = { it.services },
    childId = { it.id },
    inflateGroup = { inflater, parent -> ItemGroupBinding.inflate(inflater, parent, false) },
    inflateChild = { inflater, parent -> ItemChildBinding.inflate(inflater, parent, false) },
    bindGroup = { row, section, expanded -> row.arrow.animate().rotation(if (expanded) 180f else 0f) },
    bindChild = { row, section, service -> row.title.text = service.name },
    onChildClick = { section, service -> open(service) },
)
list.setAdapter(adapter)
adapter.submitGroups(sections)
```

```kotlin
VRExpandableList(
    groups = sections,
    groupKey = { it.id },
    childrenOf = { it.services },
    childKey = { it.id },
    expansion = viewModel.expansion,
    groupContent = { section, expanded, toggle -> GroupRow(section, expanded, Modifier.clickable(onClick = toggle)) },
    childContent = { section, service -> ServiceRow(service) },
)
```

Tapping a group toggles it. From code use `toggle`, `expand`, `collapse`, `expandAll` and `collapseAll`. With `ExpandableAdapter`, use `onChildClick` instead of `setOnItemClickListener`. Child ids only need to be unique inside their group.

## Animations

Rows can animate in the first time they are seen. Rows that appear together start one after another, and a row never animates twice, so scrolling back stays calm.

- XML: `app:vrsl_itemAnimation="slideUp"`, or `list.itemAnimation = ItemAnimation.SLIDE_UP`
- Compose: `itemAnimation = ItemAnimation.SLIDE_UP`

In Compose, setting an animation also animates rows that move or leave, so do not add `Modifier.animateItem()` yourself. The system setting that turns animations off is respected.

## Accessibility

Swipe and drag also work without a gesture. TalkBack and other services offer them as row actions: **Remove**, **Move up** and **Move down** (**Move back** and **Move forward** in grids and horizontal lists). They call the same callbacks as the gesture.

- To change the words, define the same string names in your app: `vrsl_remove`, `vrsl_move_up`, `vrsl_move_down`, `vrsl_move_back`, `vrsl_move_forward` for XML, and `vrslc_remove`, `vrslc_move_up`, `vrslc_move_down` for Compose.
- In Compose, a row with actions is read as one item. In UI tests, find a `testTag` inside such a row with `useUnmergedTree = true`.
- In Compose, if the whole row is clickable, put the actions on the clickable part:

```kotlin
PostRow(post, Modifier.clickable { open(post) }.superListRowActions())
```

## Logs

One call prints everything the list does to Logcat:

- XML: `list.enableLogs()`
- Compose: `controller.enableLogs()`

```
D/VRSuperList: Showing Content
D/VRSuperList: Clicked row 3: Post(id=4, title=Tap repair)
D/VRSuperList: Deleted row 2: Post(id=3, title=Room repaint)
D/VRSuperList: Moved row 1 to 2
D/VRSuperList: Opened group 7
D/VRSuperList: Refresh started
D/VRSuperList: Page loaded at BOTTOM: 20 rows
D/VRSuperList: Page failed at BOTTOM: java.io.IOException: offline
```

Pass your own tag with `enableLogs("MyScreen")`. To send events somewhere else, set a logger:

```kotlin
controller.logger = SuperListLogger { event -> analytics.track(event.toString()) }
```

Events are types such as `SuperListEvent.ItemClicked(position, item)`, so you can pick the ones you want. In Compose the click belongs to your own row, so report it yourself: `controller.log(SuperListEvent.ItemClicked(index, item))`.

Logs are off by default. They print the row's data, so turn them on in debug builds only: `if (BuildConfig.DEBUG) list.enableLogs()`.

## Chat

Chat starts at the newest message and loads older ones at the top. The message being read stays in place.

- XML: set `app:vrsl_stackFromEnd="true"` and `setOnLoadMoreListener(Edge.TOP) { ... }`
- Compose: pass `stackFromEnd = true` and `onLoadMoreTop = { ... }`

Put older messages at the start of the list, then call `loadMoreSucceeded(Edge.TOP, addedCount)`.

## Rules worth knowing

- Load more never runs twice at once, and never during a first load or refresh.
- After a failure it waits for the user to tap retry.
- If the first page does not fill the screen, the next one loads by itself.
- When a refresh starts, cancel your running page load. Its result is ignored by the controller.
- Return `false` from a dismiss callback to slide the row back.
- Check scrolling in a release build. Debug builds, Compose ones above all, are much slower.

## Modules

| Module | Artifact | Contents |
|---|---|---|
| `superlist` | `VRSuperListView-core` | State and load-more rules |
| `superlist-view` | `VRSuperListView` | XML view and adapter |
| `superlist-compose` | `VRSuperListView-compose` | Composables |
| `app` | | Sample app |

Moving from SuperListView? See the [migration guide](docs/MIGRATION_FROM_SUPERLISTVIEW.md).

## License

Apache License 2.0. See [LICENSE](LICENSE).
