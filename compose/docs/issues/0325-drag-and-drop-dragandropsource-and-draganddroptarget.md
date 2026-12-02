---
status: open
---

# Drag and drop: dragAndDropSource and dragAndDropTarget

Compose's drag and drop over Raven's drags inside the app and its drop callbacks. Spec: [7: Drag and drop](../spec.md#drag-and-drop-phase-5) and section 12. Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Raven: text widgets drag and drop text](archive/0323-raven-text-widgets-drag-and-drop-text.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Modifier.dragAndDropSource(transferData: (Offset) -> DragAndDropTransferData?)`: its gesture built on `detectDragGestures`' claim, then `Rdrag_begin`, `Rdrag_set_operations` and `Rdrag_set_finished_callback`.
- [ ] `DragAndDropTransferData(content, label, allowedActions, onTransferCompleted)` and `DragContent.Text`, `Files` and `App(value, type)`: an `App` value kept in a side table, with Raven carrying its type and a token; the label defaulting from the content.
- [ ] `Modifier.dragAndDropTarget(shouldStartDragAndDrop, target)` over `Rwidget_set_drop_callback`: `onEntered`, `onMoved`, `onExited` and `onDrop`; `DragAndDropEvent` with `position`, `content` and `action`; drops from other apps reach any target, and `Window(onExternalDrop)` stays the window's catch-all.
- [ ] A `TextField` dragging and taking text through change 20, with both halves arriving as `onValueChange` proposals.
- [ ] `performExternalDrop(paths, text)` on a node, beside the window's.
- [ ] Headless tests: a transfer between two nodes, refused by `shouldStartDragAndDrop`, cancelled with Escape (`onTransferCompleted(null)`), moved and copied, an `App` value, a file drop on a node, text dragged between two controlled `TextField`s, a `LazyColumn` reordered.
- [ ] The spec's sections checked against what was built; `api-coverage.md` updated.
