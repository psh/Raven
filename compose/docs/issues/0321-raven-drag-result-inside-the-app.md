---
status: open
---

# Raven: a drag's result inside the app

Tell the drag source how a drag inside the app ended, and let it be a move or a copy, so `onTransferCompleted` and moving text can work. Spec: [11: change 19](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Gestures: tap and drag detectors, draggable, and clickable on taps](archive/0320-gestures-tap-and-drag-detectors.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Rdrag_set_operations(Ruint operations)` and `Rdrag_set_finished_callback(RDragFinishedCallback callback, void* user_data)`, called right after `Rdrag_begin` as `Rdrag_set_image` is after `Rdrag_begin_external`; the callback called once per drag, however it ends (dropped and taken, dropped where nothing took it, Escape, the window closing), with what was done.
- [ ] `RDropEvent` gains `operation`: a move, or a copy while Alt/Option is held, within the source's operations (a move alone by default).
- [ ] A C test: a drop taken as a move, as a copy with Alt, one refused, and Escape, each reported once.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 19 marked made.
