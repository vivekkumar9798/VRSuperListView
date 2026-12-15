<p align="center">
  <img src="docs/images/banner.png" alt="VRSuperListView: every list your Android app needs, for XML and Jetpack Compose" width="100%" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.1%2B-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1+" />
  <img src="https://img.shields.io/badge/UI-XML_and_Compose-4F46E5?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="UI XML and Compose" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-BE185D?style=for-the-badge" alt="License Apache 2.0" />
</p>

<p align="center">
  <b>Paging, refresh, swipe, drag, sticky headers and chat, ready in one list.</b><br />
  You bring the rows. VRSuperListView does the rest.
</p>

<p align="center">
  <a href="#-install">Install</a> &nbsp;•&nbsp;
  <a href="#-your-first-list">Your first list</a> &nbsp;•&nbsp;
  <a href="#-what-you-get">What you get</a> &nbsp;•&nbsp;
  <a href="docs/GUIDE.md">Full guide</a>
</p>

## 👀 See it move

<table>
  <tr>
    <td align="center"><img src="docs/gifs/list.gif" alt="Scrolling a list, deleting a row by swipe, pull to refresh" width="230" /><br /><b>List</b><br />Swipe and refresh</td>
    <td align="center"><img src="docs/gifs/grid.gif" alt="Scrolling a two column grid" width="230" /><br /><b>Grid</b><br />Loads as you scroll</td>
    <td align="center"><img src="docs/gifs/chat.gif" alt="Scrolling a chat and sending a message" width="230" /><br /><b>Chat</b><br />Starts at the newest</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/gifs/expandable.gif" alt="Opening and closing groups" width="230" /><br /><b>Expandable</b><br />Tap to open a group</td>
    <td align="center"><img src="docs/gifs/types.gif" alt="Carousel, staggered grid and sticky headers" width="230" /><br /><b>Many layouts</b><br />Carousel, staggered, sticky</td>
    <td align="center"><img src="docs/gifs/reorder.gif" alt="Holding and dragging rows" width="230" /><br /><b>Reorder</b><br />Hold and drag</td>
  </tr>
</table>

## 📦 Install

**1.** Add JitPack in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

**2.** Add the library in `app/build.gradle.kts`. Take the one you need, or both:

```kotlin
dependencies {
    implementation("com.github.vivekkumar9798.VRSuperListView:VRSuperListView:1.0.1")
    implementation("com.github.vivekkumar9798.VRSuperListView:VRSuperListView-compose:1.0.1")
}
```

The first is for XML, the second for Compose. Sync, and you are ready.

## 🚀 Your first list

### Jetpack Compose

```kotlin
val controller = rememberSuperListController()
LaunchedEffect(names) { controller.showItems(isEmpty = names.isEmpty()) }

VRSuperList(items = names, key = { it }, controller = controller) { _, name ->
    Text(name, Modifier.padding(16.dp))
}
```

### XML

```xml
<io.github.vivekkumar9798.superlist.view.VRSuperListView
    android:id="@+id/list"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

```kotlin
val adapter = BindingListAdapter<String, ItemNameBinding>(
    idOf = { it },
    inflate = { inflater, parent, _ -> ItemNameBinding.inflate(inflater, parent, false) },
    bind = { row, name -> row.title.text = name },
)
binding.list.setAdapter(adapter)
adapter.submitList(names)
binding.list.controller.showItems(isEmpty = names.isEmpty())
```

### Want more? Add one line

| I want | XML | Compose |
|---|---|---|
| Pull to refresh | `setOnRefreshListener { }` | `onRefresh = { }` |
| Next page while scrolling | `setOnLoadMoreListener(Edge.BOTTOM) { }` | `onLoadMoreBottom = { }` |
| Swipe to delete | `enableSwipeToDismiss { true }` | `SwipeToDismissItem(onDismiss = { true }) { }` |
| Drag to reorder | `enableDragToReorder { from, to -> true }` | `onMove = { from, to -> }` |
| Sticky headers | `setStickyHeader { position -> false }` | `isStickyHeader = { item -> false }` |
| Row animation | `itemAnimation = ItemAnimation.SLIDE_UP` | `itemAnimation = ItemAnimation.SLIDE_UP` |
| Two columns | `spanCount = 2` | `VRSuperGrid(columns = GridCells.Fixed(2))` |
| Logs | `enableLogs()` | `controller.enableLogs()` |

Loading real pages from a server? The guide has a [complete ViewModel](docs/GUIDE.md#how-it-works) you can copy.

## ✨ What you get

| | |
|---|---|
| 📜 **Every common list** | List, grid, staggered grid, carousel, expandable, chat, sticky headers |
| ♾️ **Paging that stays out of sight** | The next page loads before the user reaches the end, at the bottom or the top |
| 🎭 **All the states** | Loading, empty, error with retry, and refresh, each one replaceable |
| 👆 **Gestures** | Swipe to dismiss and drag to reorder, also usable with TalkBack |
| 🎨 **Your look** | Background, corners, shadow, border, font, colors and dividers from one place |
| 🎬 **Animations** | Fade, slide up, slide from the side, pop and flip |
| 🪵 **Logs** | One call prints clicks, deletes, moves and page loads (in Compose, report clicks from your own row) |

## ⚡ Smooth on a 120 Hz phone

Share of frames shown at the full 120 Hz during fast scrolling. Release build, on a Realme RMX3943 with Android 16:

| Compose list | XML list | Android Settings, for comparison |
|:---:|:---:|:---:|
| **99%** | **97%** | 100% |

## 📚 Learn more

- [Full guide](docs/GUIDE.md): every feature, attribute and method
- [Moving from SuperListView](docs/MIGRATION_FROM_SUPERLISTVIEW.md): old call, new call
- [Sample app](app): all the screens above, in XML and Compose. Clone, open in Android Studio and press Run

## License

[Apache License 2.0](LICENSE). Free to use in personal and commercial apps.

<p align="center"><b>Did it save you some time? Give it a ⭐</b></p>
