---
status: closed
---

# Drag and drop: dragAndDropSource and dragAndDropTarget

Compose's drag and drop over Raven's drags inside the app and its drop callbacks. Spec: [7: Drag and drop](../spec.md#drag-and-drop-phase-5) and section 12. Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Raven: text widgets drag and drop text](archive/0323-raven-text-widgets-drag-and-drop-text.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Modifier.dragAndDropSource(transferData: (Offset) -> DragAndDropTransferData?)`: its gesture built on `detectDragGestures`' claim, then `Rdrag_begin`, `Rdrag_set_operations` and `Rdrag_set_finished_callback`.
- [x] `DragAndDropTransferData(content, label, allowedActions, onTransferCompleted)` and `DragContent.Text`, `Files` and `App(value, type)`: an `App` value kept in a side table, with Raven carrying its type and a token; the label defaulting from the content.
- [x] `Modifier.dragAndDropTarget(shouldStartDragAndDrop, target)` over `Rwidget_set_drop_callback`: `onEntered`, `onMoved`, `onExited` and `onDrop`; `DragAndDropEvent` with `position`, `content` and `action`; drops from other apps reach any target, and `Window(onExternalDrop)` stays the window's catch-all.
- [x] A `TextField` dragging and taking text through change 20, with both halves arriving as `onValueChange` proposals.
- [x] `performExternalDrop(paths, text)` on a node, beside the window's.
- [x] Headless tests: a transfer between two nodes, refused by `shouldStartDragAndDrop`, cancelled with Escape (`onTransferCompleted(null)`), moved and copied, an `App` value, a file drop on a node, text dragged between two controlled `TextField`s, a `LazyColumn` reordered.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated.

## Resolution

Built on 2026-12-01.

- **Types** in `compose-raven-ui`'s `raven.compose.ui.draganddrop`: `DragAndDropTransferData(content, label, allowedActions, onTransferCompleted)`, `DragContent.Text`, `Files` and `App(value, type)`, `DragAndDropTransferAction` (`Copy`, `Move`, `Link`), `DragAndDropEvent(position, content, action)` and `DragAndDropTarget` (`onDrop`, `onEntered`, `onMoved`, `onExited`). `startTransfer` (`@InternalComposeRavenApi`) maps the content to Raven's type and data (`text/plain`; `compose-raven/files`, paths by line; an `App`'s own type and a token into a side table), with the label defaulting from the content, `Rdrag_set_operations` from the allowed actions, and `Rdrag_set_finished_callback` telling `onTransferCompleted` (null for nothing done) and dropping the token.
- **Modifiers** in `compose-raven-foundation`'s `raven.compose.foundation.draganddrop`: `dragAndDropSource(transferData)` as a pointer handler (a primary press, even one a child consumed, past the slop: the data for the press's position, the pointer claimed, the transfer started); `dragAndDropTarget(shouldStartDragAndDrop, target)` as a widget-attached element over `Rwidget_set_drop_callback`, which makes its widget hit-testable. Content is null while another application's drag hovers. `PointerInputScope.widget` (`@InternalComposeRavenApi`) gives a gesture its widget.
- **A fast drag**: `awaitTouchSlop` takes Raven's Exit past the slop as reaching it (the Exit carries where the pointer went), so a quick drag out of a small row starts; `detectDragGestures` and `draggable` gain it too.
- **Text widgets**: `TextField` drags and takes text through change 20 with no new API, both halves arriving as `onValueChange`. Raven fix `fee505f`: a drop from another application that a text widget refuses (files) goes on to the window's callback, so `Window(onExternalDrop)` stays the catch-all; `samples/notepad`'s test now expects dropped text where it lands.
- **`performExternalDrop(paths, text)`** on a node, in `compose-raven-test`.
- **Tests**: `DragAndDropTest` (8): a transfer between two nodes (entered, dropped, a move), refused by `shouldStartDragAndDrop`, cancelled with Escape, a copy with Alt, an `App` value arriving as itself, files and text from another application on a node, text moved between two controlled `TextField`s, and a `LazyColumn` reordered with plain modifiers. Every module's `macosArm64Test` passes.
- Spec section 7 (as built) and `api-coverage.md` (911 of 1,731).
