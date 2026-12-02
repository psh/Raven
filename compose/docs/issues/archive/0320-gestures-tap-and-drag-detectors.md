---
status: closed
---

# Gestures: tap and drag detectors, draggable, and clickable on taps

The gesture detectors over `pointerInput`, and `clickable` rebuilt on them. Spec: [7: Gestures](../spec.md#gestures-phase-5) and section 12. Planned in [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).

**Depends on:** [Gestures: pointerInput and PointerEvent in Compose's shape](archive/0319-gestures-pointerinput-and-pointerevent-in-composes-shape.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `detectTapGestures(onPress, onTap, onDoubleTap, onLongPress)`: primary button only; a long press claims the pointer; an Exit cancels a tap nobody has claimed.
- [x] `detectDragGestures` and `detectHorizontalDragGestures` / `detectVerticalDragGestures`: a drag claims the pointer past the slop.
- [x] `Modifier.draggable(state, orientation)` with `rememberDraggableState`.
- [x] `clickable` and `combinedClickable(onClick, onDoubleClick, onLongClick)` rebuilt on `detectTapGestures`: consumption respected, a release outside the widget cancels, `onDoubleClick` from Raven's click count; their semantics kept.
- [x] Headless tests with `performMouseInput`: tap, double tap, long press, a drag in each orientation, a child's tap against a parent's drag, a click cancelled outside, a long click; the existing `clickable` tests unchanged.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated.

## Resolution

Built on 2026-12-01, in `compose-raven-foundation`'s new `raven.compose.foundation.gestures`.

- **`detectTapGestures(onDoubleTap, onLongPress, onPress, onTap)`**, with `PressGestureScope` (`awaitRelease`, `tryAwaitRelease`), `GestureCancellationException`, `awaitEachGesture`, `awaitAllPointersUp` and `waitForUpOrCancellation`. Primary button only; `onPress` runs undispatched as the button goes down; a double tap waits the double-tap time (no sooner than 40 ms), as in Compose; a long press calls `onLongPress`, claims the pointer and consumes until the release; an Exit, a move outside or a consumed event cancels.
- **`detectDragGestures`, `detectHorizontalDragGestures`, `detectVerticalDragGestures`** and `Orientation`: past the slop (along the axis, or as a distance) the drag claims the pointer; `onDragStart` gets where the press was, the first `onDrag` what lies beyond the slop; `onDragEnd` on the release, `onDragCancel` when another gesture takes the pointer. A press a child's tap consumed can still become a drag.
- **`Modifier.draggable(state, orientation, enabled, onDragStarted, onDragStopped, reverseDirection)`**, `DraggableState(onDelta)`, `rememberDraggableState`, `DragScope` and `MutatePriority`: the deltas go through `state.drag(MutatePriority.UserInput)`; a drag cancels one of the same or a lower priority. Left out: `interactionSource`, `startDragImmediately`, and a velocity (0) for `onDragStopped`.
- **`clickable` and `combinedClickable(enabled, onLongClick, onDoubleClick, onClick)`** run on the tap detector, reading their latest callbacks; `onDoubleClick` keeps Raven's click count (no waiting), a long click isn't a click.
- **`performMouseInput`'s `doubleClick`** now waits 50 ms of the test clock between its clicks, past the shortest double tap.
- **Tests**: `GesturesTest` (8): a tap and where it was, a double tap and a single tap after the double-tap time, a long press with `onPress` and `tryAwaitRelease`, a drag past the slop that keeps the pointer outside the widget, each orientation ignoring the other axis, a parent's drag cancelling a child's click, a long click that isn't a click, and `draggable` with `reverseDirection` and `enabled`. The existing `clickable` tests pass unchanged; every module's `macosArm64Test` passes.
- Spec section 7 and two section 12 rows (`draggable`'s missing velocity, `onDoubleClick` on Raven's count). No Raven API, so `api-coverage.md` is unchanged.
