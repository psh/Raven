---
status: open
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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
