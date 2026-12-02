---
status: open
---

# Raven: text widgets drag and drop text

Have Raven's text widgets drag their selection and take dropped text, as native text fields do. No new API: it is their own behaviour. Spec: [11: change 20](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Raven: a drag's result inside the app](archive/0321-raven-drag-result-inside-the-app.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] In `textedit.c` (and so `text_input.c` and `text_editor.c`): a press inside the selection followed by a move past the slop starts `Rdrag_begin` with the type `text/plain` and the selected text, allowing a move and a copy; a press inside the selection released without moving places the caret there, as before.
- [ ] The fields are drop targets for `text/plain` drags and text from other apps: a drop caret follows the pointer, and a drop inserts the text there and selects it.
- [ ] A move removes the text at the source once the drop was taken (change 19's result), as one undo step; a move within one field moves it there.
- [ ] On touch, the same with a long press: a finger long-pressing inside the selection drags it, as `R_TOUCH_LONG_PRESS_DRAG` does ([Touch and pen: long press](archive/0370-touch-and-pen-long-press.md)); a swipe still scrolls and a tap still places the caret.
- [ ] A C test: a drag within a field, between two fields, a copy with Alt, a drop refused by a read-only field, Escape leaving both untouched.
- [ ] One commit on `compose-raven`, the reference updated, spec section 11's change 20 marked made.
