---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0288]
assignee: Paul Hawke
---

# Gestures and drag: nested scroll

## Question

Whether and how compose-raven offers `Modifier.nestedScroll` and scroll-linked effects such as collapsing toolbars. They need two Raven changes: a scroll offered to a callback before the scroll box applies it, reporting what is left; and the scroll box's drawn offset, so an effect follows the smooth scroll rather than its target (today `ScrollState.value` reaches the target at once, a frame late). Which of the two are worth it, the shape of `NestedScrollConnection` that results, and what proves it. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **In scope**: `Modifier.nestedScroll(connection)` with `NestedScrollConnection.onPreScroll(available, source): Offset` and `onPostScroll(consumed, available, source): Offset`, for the Raven scroll box under `VerticalScroll`, `HorizontalScroll`, `LazyColumn` and `LazyRow`. The usual reason for it is a collapsing toolbar or header, which matters most on Raven's iOS and Android platforms.
- **Fork change: a scroll hook.** `Rscroll_box_set_scroll_hook(box, callback)`: the box offers each delta from the user to its callback before applying it (pre: how much did others take?) and after (post: what was left over?). Raven tells only the box itself. compose-raven walks the `NestedScrollConnection`s in the box node's ancestors in Kotlin, in Compose's order: pre goes outermost first, post innermost first. Raven's whole-event wheel chaining between scroll boxes (a box at the end of its range lets the wheel bubble up) is unchanged.
- **Fork change: the drawn offset.** `Rscroll_box_get_drawn_offset`, and an animated `set_offset`. `ScrollState.value` follows what is drawn, every frame while the box glides, so scroll-linked effects move with the content rather than jumping to the target. `animateScrollTo` glides with Raven's spring and returns when it settles, instead of jumping.
- **What is offered**: wheel and trackpad scrolling and touch drags as `NestedScrollSource.UserInput`, and each step of Raven's glide after a fling as `SideEffect`. Scrollbar drags, keys and `scrollTo` are not offered, as in Compose. Deltas are at the target, as Raven applies them, so wheel notches (48 dp) reach connections whole. A smooth collapsing header animates its own height towards what it took, for example with `animateDpAsState`.
- **Port gaps for section 12**: no `onPreFling` or `onPostFling`, because Raven runs the glide and connections see its steps as `SideEffect`; no `NestedScrollDispatcher`, so a custom `draggable` or `pointerInput` can't join the chain; `ListView` and `TreeView` scroll inside their own widgets and have no nested scroll; wheel notches reach connections whole.
- **Batch 11's proof**: a new sample, `samples/board`, a board of cards in columns. Cards reorder within a column and move between columns (`dragAndDropSource` and `dragAndDropTarget` on `LazyColumn` items), respond to tap, double-tap and long-press, and have text fields that text can be dragged between. The board also has a collapsing header (`nestedScroll`, animating its own height) and a column resized by a dragged handle (`draggable`). The headless tests decided in [Gestures and drag: pointerInput and drag gestures](0288-gestures-and-drag-pointerinput-and-drag-gestures.md) and [Gestures and drag: drag and drop inside the app](0289-gestures-and-drag-drag-and-drop-inside-the-app.md) cover the detail. Porting Raven's `examples/transfer` can follow once dragging out of the app leaves the map's fog.
