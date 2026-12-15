# VRSuperListView

A list library for Android with one state model and two native UIs: `VRSuperListView` for XML screens and `VRSuperList` / `VRSuperGrid` for Jetpack Compose. It is a from-scratch replacement for SuperListView.

| Home | List | Grid | Chat |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.png" width="180" /> | <img src="docs/screenshots/list.png" width="180" /> | <img src="docs/screenshots/grid.png" width="180" /> | <img src="docs/screenshots/chat.png" width="180" /> |

## What it does

- List and grid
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
| `vrsl_stackFromEnd` | Start at the last row. Lists only | false |
| `vrsl_loadMoreThreshold` | Load more when this many rows or fewer are unseen. About two pages feels seamless | 30 |
| `vrsl_itemAnimation` | `none`, `fade`, `slideUp`, `slideSide`, `pop`, `flip` | none |
| `vrsl_loadingLayout`, `vrsl_emptyLayout` | Replace the loading and empty layouts | built in |
| `vrsl_errorLayout` | Replace the error layout. Give the retry button `@id/vrsl_retry` | built in |
| `vrsl_loadMoreLayout` | Replace the page loader. Use `@id/vrsl_progress` and `@id/vrsl_retry` | built in |
| `vrsl_divider`, `vrsl_dividerHeight` | Line between rows. Lists only | none |
| `vrsl_horizontalSpacing`, `vrsl_verticalSpacing` | Gaps between items | 0 |
| `vrsl_listPadding`, and `Top`, `Bottom`, `Start`, `End` | Padding of the list | 0 |
| `vrsl_clipToPadding` | Clip rows at the padding | true |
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

## Animations

Rows can animate in the first time they are seen. Rows that appear together start one after another, and a row never animates twice, so scrolling back stays calm.

- XML: `app:vrsl_itemAnimation="slideUp"`, or `list.itemAnimation = ItemAnimation.SLIDE_UP`
- Compose: `itemAnimation = ItemAnimation.SLIDE_UP`

In Compose, setting an animation also animates rows that move or leave, so do not add `Modifier.animateItem()` yourself. The system setting that turns animations off is respected.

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
