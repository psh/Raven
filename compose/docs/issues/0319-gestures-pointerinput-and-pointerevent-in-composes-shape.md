---
status: open
---

# Gestures: pointerInput and PointerEvent in Compose's shape

Offer Compose's coroutine pointer input, with `PointerEvent` in Compose's shape. Spec: [7: Gestures](../spec.md#gestures-phase-5) and section 12. Planned in [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).

**Depends on:** [Raven: pointer capture](archive/0317-raven-pointer-capture.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `PointerEvent` reshaped into Compose's form (`changes`, `type`, `buttons`, `keyboardModifiers`, Compose Desktop's `button`) and `PointerInputChange` (`id`, `position`, `previousPosition`, `pressed`, `previousPressed`, `uptimeMillis`, `type`, `isConsumed`, `consume()`, `positionChange()`, `scrollDelta`); `onPointerEvent`'s users in the samples and tests migrated.
- [ ] `Modifier.pointerInput(keys) { awaitPointerEventScope { } }` with `awaitPointerEvent()` and `awaitFirstDown()`: the block on `RavenDispatcher`, restarted when its keys change and cancelled when its node leaves; the restricted scope resumed inside Raven's callback, so a `consume()` reaches Raven; `withTimeout` and `withTimeoutOrNull` inside it.
- [ ] The dispatch rules: every pointer handler on a node sees the event, innermost first, with one consumed flag; a consumed event keeps bubbling while an ancestor node has a pointer handler, and stops at Raven only when none would look at it.
- [ ] Claiming the pointer: a per-window pointer dispatcher that captures through `Rwidget_capture_pointer` and hands every other waiting gesture one final consumed event.
- [ ] `LocalViewConfiguration`: long press 400 ms, the double-tap window from Raven's click timing, touch slop 8 dp; its timers on `mainClock` in tests.
- [ ] `performMouseInput { moveTo, moveBy, press, release, click, doubleClick, longClick, scroll }` in `compose-raven-test`, over `Rwindow_inject_mouse_*`.
- [ ] Headless tests: events and their changes, consumption across nodes and on one node, a claim cancelling another gesture, restart on a key change, the long-press timeout on `mainClock`.
- [ ] The spec's sections checked against what was built; `api-coverage.md` updated.
