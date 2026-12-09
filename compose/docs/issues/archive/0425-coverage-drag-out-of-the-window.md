---
status: closed
---

# Coverage: drag out of the window

Dragging data out to other applications, a drag's picture, and the drop highlight. Parked as
"waiting for an app", filed from the [ceiling count](../api-coverage.md#ceiling). The fork's drag
result inside the app is proposed upstream in
[0322](on-hold/0322-propose-drag-result-inside-the-app-upstream.md).

7 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Drag and drop

- `Rdrag_begin_external`: Lets the user drag data out of the window, to another application: a picture into a document, files into the file manager, text into an editor. `items` is one content in several formats (RDataItem, copied): the target ta.
- `Rdrag_cancel`: Ends the drag in progress without dropping (the target receives R_DROP_LEAVE).
- `Rdrag_external_supported`: R_TRUE when the window system lets Raven drag data out of its windows (Rdrag_begin_external).
- `Rdrag_set_image`: The picture that follows the pointer during the drag given by Rdrag_begin_external (RGBA8 pixels, straight alpha, tightly packed, copied), held by the pointer at its center. Call it right after Rdrag_begin_external. With.
- `Rdrop_set_highlight_rect`: During R_DROP_ENTER / R_DROP_MOVE only: choose Raven's highlight in target-local logical units (window-local for a window callback). Clipped to the target; zero width or height hides it without refusing the drop. Each ca.
- `Rtile_view_set_drag_data_callback`
- `Rtile_view_set_drag_out_callback`: Tiles can be dragged out of the window, to other applications: when the user starts dragging the selected tiles (`index` is the one under the pointer), the callback gives their data by calling Rdrag_begin_external (the p.

Proposed: An external target for `dragAndDropSource` (files, text), with a picture; the drop highlight from `dragAndDropTarget`; TileView items dragged out.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. 6 of the 7 functions bound and 1 written off. Raw coverage 1,136 to 1,142
(64%); of the usable API, 1,142 of 1,152 (99%).

**Bound**:

- **Out of the window** (compose-raven-ui): `DragAndDropTransferData` gains two parameters.
  - `externalData: List<MimeData> = defaultExternalData(content)`: text goes out as `text/plain`,
    files as a `text/uri-list` of `file://` URIs, and an `App` value stays in. An empty list keeps
    any transfer in.
    - After `Rdrag_begin`, `startTransfer` gives the drag its data for outside with
      `Rdrag_begin_external`. The drag stays with the app's drop targets until the pointer leaves
      the window, and comes back to them with its content.
    - `onTransferCompleted` is told what the other application did, through the drag's own
      finished callback.
  - `dragImage: RgbaImage?` (named `DragImage` at first, renamed in 0426 to serve the clipboard too) (`Rdrag_set_image`): straight RGBA pixels. An `ImageBitmap` can't be
    read back, and `Pixels` is internal API.
  - `isExternalDragSupported` (`Rdrag_external_supported`).
  - `MimeData(mimeType, bytes)`, with `MimeData.text(…)` and `MimeData.files(…)`, is in
    `raven.compose.ui.platform`, so the clipboard ticket can use it too.
- **TileView** (compose-raven-foundation): `dragOut: ((List<T>) -> ExternalDragData?)?`.
  - It goes over `Rtile_view_set_drag_out_callback`, registered only while there is a handler,
    since the callback's presence is what lets the tiles leave.
  - It is given the selected items, and starts `ExternalDragData(data, image, allowedActions,
    onCompleted)` through a new internal `startExternalDrag`.
  - With `draggable` too, the drag goes to the app's drop targets first.
- **The drop highlight**: `DragAndDropTarget.highlightOf(event): Rect?` (`Rdrop_set_highlight_rect`).
  - It is asked as an accepted transfer enters and moves, in the target's own coordinates.
  - Null is the whole target, Raven's default. An empty rect shows none and still accepts.
  - `Rect` is new in `raven.compose.ui.geometry`: compose-raven had none.
- **Cancel**: `WindowController.cancelDragAndDrop()` (`Rdrag_cancel`), as Escape does.

**Written off**: `Rtile_view_set_drag_data_callback`. Raven's indices, turned into keys at the
target, stand for an app's own drag data inside the app. What leaves the window is `dragOut`'s.

**Sample**: none fits. No sample has data that other applications take.

**Docs**: `spec.md`'s Drag and drop section.

**Tests**:

- **`DragOutTest`** (foundation): 10. The headless window system holds a drag out of the window
  until the test ends it (`Rwindow_inject_drag_end`).
  - Text leaves the window and its source is told the other application copied it.
  - Dropped inside, a transfer never leaves.
  - An app's value, or an empty list, stays in.
  - An app's value goes out with data of its own.
  - The window cancels a drag.
  - Three highlights (a part, an empty one, an upside-down one) reach Raven without an error,
    and the drop is still accepted.
  - Selected tiles are dragged out and told what the target did.
  - The URI list's encoding, and the drag image's checks.
- **What isn't tested**: a highlight as drawn. A headless capture shows no drop highlight, not
  even Raven's default, so only what reaches Raven is checked.
- **Suites**: compose-raven-ui 165, foundation 630, xml 77, mcp 10; the board sample's 6.
