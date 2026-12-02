---
status: closed
---

# Raven: text widgets drag and drop text

Have Raven's text widgets drag their selection and take dropped text, as native text fields do. No new API: it is their own behaviour. Spec: [11: change 20](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Raven: a drag's result inside the app](archive/0321-raven-drag-result-inside-the-app.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] In `textedit.c` (and so `text_input.c` and `text_editor.c`): a press inside the selection followed by a move past the slop starts `Rdrag_begin` with the type `text/plain` and the selected text, allowing a move and a copy; a press inside the selection released without moving places the caret there, as before.
- [x] The fields are drop targets for `text/plain` drags and text from other apps: a drop caret follows the pointer, and a drop inserts the text there and selects it.
- [x] A move removes the text at the source once the drop was taken (change 19's result), as one undo step; a move within one field moves it there.
- [ ] *(handed on to [Raven: a touch long press that drags](0375-raven-a-touch-long-press-that-drags.md))* On touch, the same with a long press: a finger long-pressing inside the selection drags it, as `R_TOUCH_LONG_PRESS_DRAG` does ([Touch and pen: long press](archive/0370-touch-and-pen-long-press.md)); a swipe still scrolls and a tap still places the caret.
- [x] A C test: a drag within a field, between two fields, a copy with Alt, a drop refused by a read-only field, Escape leaving both untouched.
- [x] One commit on `compose-raven`, the reference updated, spec section 11's change 20 marked made.

## Resolution

Built on 2026-12-01, in commit `5653a0f`, for the mouse; the touch long press is handed on.

- **A class hook** (`rvn_widget_class_t.drop`): a widget that is a drop target of its own, called as an `RDropCallback` would be when the application gave the widget none; an application's callback replaces it. The window's drag finds such widgets as targets.
- **`TextInput`** (over `textedit.c`, which gains `rvn_textedit_x_at`) and **`TextEditor`**: a single press of the left button inside the selection (no Shift, one cursor) is held; moved past 4 units it starts `Rdrag_begin(widget, "text/plain", text, text)`, allowing a move and a copy (a copy only from a read-only widget); released without moving, it places the caret there. Both take `text/plain` drags and anything from other applications (only known as text on the drop): the highlight becomes a 2-unit caret where the text would go, and the drop inserts it there, selected, and focuses the widget; neither drops a selection onto itself, and a read-only or password one refuses. A field turns dropped line breaks into spaces.
- **Moves**: across widgets, the source removes its text once the drop was taken (`Rdrag_set_finished_callback`), if the text is still where it was; within one widget, the drop moves it itself (taken out first, so the place shifts back). In an editor the removal and the insertion are one step of the history.
- **Touch** isn't built here: `R_TOUCH_LONG_PRESS_DRAG` comes with change 30, later in the sequence, so the deliverable moved to [Raven: a touch long press that drags](../0375-raven-a-touch-long-press-that-drags.md).
- **`test_text_drag_and_drop`** in `tests/test_widgets.c`: a word moved within a field, a press in the selection released in place, a move and an Alt copy between fields, a read-only field refusing, Escape, a field's text into an editor, and an editor's line moved down and undone in one step. All 108 C tests pass.
- **Docs**: `Rdrag_begin`'s comment in `raven_window.h` (and so the bindings' comments) and `docs/reference.html` describe the text widgets' behaviour. Spec section 11's change 20 is marked made. The upstream proposal is [Propose text drag and drop upstream](../on-hold/0324-propose-text-drag-and-drop-upstream.md), on hold, with its commit noted.
