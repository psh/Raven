---
status: open
wayfinder: grilling
parent: 0287
blocked_by: [0288]
assignee: null
---

# Gestures and drag: drag and drop inside the app

## Question

How drags inside the app and drop targets on widgets are exposed: `Modifier.dragAndDropSource` / `Modifier.dragAndDropTarget` over `Rdrag_begin` and `Rwidget_set_drop_callback`, beyond phase 2's `Window(onExternalDrop)`; what a drag carries (text, files, an app value), the drag image, and the item at a point that [Lists at scale: TreeView expansion and item operations](archive/0217-lists-at-scale-treeview-expansion-and-item-operations.md) left waiting for drags (reordering a list or tree). From [compose-raven phase 5 spec](maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

It also covers **dragging selected text**, handed on by [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md). That can only be done inside a text field, so it is a Raven change to its text widgets (`textedit.c`, `text_input.c`, `text_editor.c`). A press inside the selection plus a move past the slop calls `Rdrag_begin` with the text as `text/plain`: a move within the app, or a copy with Alt/Option. The fields accept text drops at the caret under the pointer, with a drop caret shown while dragging. Dragging out to other apps (`Rdrag_begin_external`) may follow. This ticket decides how that fits with `dragAndDropSource` and `dragAndDropTarget`, and whether `detectDragGesturesAfterLongPress` is needed.
