---
status: open
---

# Drag and drop: TreeView and TileView

TreeView and TileView as drag sources and drop targets, over Raven's own drags of their items. Spec: [7: Drag and drop](../spec.md#drag-and-drop-phase-5). Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Drag and drop: dragAndDropSource and dragAndDropTarget](archive/0325-drag-and-drop-dragandropsource-and-draganddroptarget.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `TreeView(draggable)` and `TileView(draggable)`, default off: the selected items dragged as `DragContent.App` of their keys, mapped from Raven's handles or indices (`Rtree_view_set_drag_type`, `Rtile_view_set_drag_type`), with the result reported through change 19.
- [ ] `TreeViewState.itemAt(position)` and `TileViewState.itemAt(position)` (`*_get_item_at`), for drop targets placed on them.
- [ ] `showDropHighlight(key)` on both states (null clears it), and the whole-tree highlight on `TreeViewState` (`*_set_drop_highlight`).
- [ ] Headless tests: items of a tree dragged onto another item (reordering a tree), tiles dropped on a node, the item at a point, the highlight.
- [ ] The spec's sections checked against what was built; `api-coverage.md` updated (the TreeView and TileView rows).
