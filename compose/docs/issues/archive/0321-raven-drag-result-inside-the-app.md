---
status: closed
---

# Raven: a drag's result inside the app

Tell the drag source how a drag inside the app ended, and let it be a move or a copy, so `onTransferCompleted` and moving text can work. Spec: [11: change 19](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).

**Depends on:** [Gestures: tap and drag detectors, draggable, and clickable on taps](archive/0320-gestures-tap-and-drag-detectors.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rdrag_set_operations(Ruint operations)` and `Rdrag_set_finished_callback(RDragFinishedCallback callback, void* user_data)`, called right after `Rdrag_begin` as `Rdrag_set_image` is after `Rdrag_begin_external`; the callback called once per drag, however it ends (dropped and taken, dropped where nothing took it, Escape, the window closing), with what was done.
- [x] `RDropEvent` gains `operation`: a move, or a copy while Alt/Option is held, within the source's operations (a move alone by default).
- [x] A C test: a drop taken as a move, as a copy with Alt, one refused, and Escape, each reported once.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 19 marked made.

## Resolution

Built on 2026-12-01, in commit `e545919`.

- **`raven_window.h`** gains `Rdrag_set_operations(Ruint)` (0 is a move, the default) and `Rdrag_set_finished_callback(RDragFinishedCallback, void*)`, both for the drag `Rdrag_begin` started last, and `RDropEvent.operation`. `RDragFinishedCallback`'s documentation now covers both drags.
- **`window.c`**: the window keeps the drag's operations and callback; every end of a drag inside goes through `rvn_window_drag_end(window, operation)`, which tells the source once, after its state is cleared: the drop's operation when a target took it, `NONE` when refused or dropped on nothing, on Escape, another button, `Rdrag_cancel`, a new `Rdrag_begin`, and when its window is destroyed. A drop's operation is a copy while Alt is held and the source allows one, else a move, a copy or a link, in that order, within what it allows.
- **Beyond the plan**: a drop from another application has `operation` copy; a drag inside that leaves the window hands its callback to the window system's drag (`g_drag_out`), and its source learns what the other application did, or the operation of a drop back in a window of the application.
- **`test_drag_result`** in `tests/test_widgets.c`: a move by default, told to the source; a copy with Alt; a copy from a source that only copies; a move with Alt from one that only moves; a refused drop; Escape, not told again on the release; a new drag; the window closing; the setters outside a drag. All 108 C tests pass (`test_pdf` skipped without PDFium).
- **Bindings** regenerated (20 files), `bindgen.py --check` passing; **`docs/reference.html`** gains `RDragFinishedCallback`, the two functions, their index links and the field.
- **Spec** section 11's change 19 marked made; `api-coverage.md` refreshed (1,731 declared). The upstream proposal is [Propose a drag's result inside the app upstream](../on-hold/0322-propose-drag-result-inside-the-app-upstream.md), on hold, with its commit noted.
