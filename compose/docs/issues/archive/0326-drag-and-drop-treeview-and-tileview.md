---
status: closed
---

# Drag and drop: TreeView and TileView

TreeView and TileView as drag sources and drop targets, over Raven's own drags of their items. Spec: [7: Drag and drop](../spec.md#drag-and-drop-phase-5). Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Drag and drop: dragAndDropSource and dragAndDropTarget](archive/0325-drag-and-drop-dragandropsource-and-draganddroptarget.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `TreeView(draggable)` and `TileView(draggable)`, default off: the selected items dragged as `DragContent.App` of their keys, mapped from Raven's handles or indices (`Rtree_view_set_drag_type`, `Rtile_view_set_drag_type`), with the result reported through change 19.
- [x] `TreeViewState.itemAt(position)` and `TileViewState.itemAt(position)` (`*_get_item_at`), for drop targets placed on them.
- [x] `showDropHighlight(key)` on both states (null clears it), and the whole-tree highlight on `TreeViewState` (`*_set_drop_highlight`).
- [x] Headless tests: items of a tree dragged onto another item (reordering a tree), tiles dropped on a node, the item at a point, the highlight.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the TreeView and TileView rows).

## Resolution

Built on 2026-12-01.

- **`TreeView(draggable)` and `TileView(draggable)`**, default off: Raven's own drag of the selection (`Rtree_view_set_drag_type`, `Rtile_view_set_drag_type`) with the type `TreeViewDragType` or `TileViewDragType` (`"TreeView"`, `"TileView"`). The view registers itself as a drag source (`registerDragSource`, `@InternalComposeRavenApi`, in `raven.compose.ui.draganddrop`), so a drop target receives `DragContent.App` of a list of the items' keys, turned back from Raven's handles or indices; unregistered when the view leaves. Raven's drag allows a move, the default; with no source modifier there is nothing more to tell the app of its end, so no callback was added.
- **`TreeViewState.itemAt(position)`, `showDropHighlight(key, wholeTree = false)`** and **`TileViewState.itemAt(position)`, `showDropHighlight(key)`**, over `*_get_item_at` and `*_set_drop_highlight`; null in the empty space, or clears. The highlights go through `treeCalls` and a new `tileCalls`, which the tests replace, as Raven has no getters.
- **Tests**: `ViewDragAndDropTest` (3): a tree's item dragged onto another item to reorder the tree (and `itemAt` in the empty space), two tiles dropped on a node, and both states' highlights. Every module's `macosArm64Test` passes.
- Spec section 7 (as built); `api-coverage.md` (917 of 1,731, the controls row and the drag-and-drop gap).
