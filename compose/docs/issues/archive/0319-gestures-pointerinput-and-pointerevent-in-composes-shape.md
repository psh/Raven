---
status: closed
---

# Gestures: pointerInput and PointerEvent in Compose's shape

Offer Compose's coroutine pointer input, with `PointerEvent` in Compose's shape. Spec: [7: Gestures](../spec.md#gestures-phase-5) and section 12. Planned in [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).

**Depends on:** [Raven: pointer capture](archive/0317-raven-pointer-capture.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `PointerEvent` reshaped into Compose's form (`changes`, `type`, `buttons`, `keyboardModifiers`, Compose Desktop's `button`) and `PointerInputChange` (`id`, `position`, `previousPosition`, `pressed`, `previousPressed`, `uptimeMillis`, `type`, `isConsumed`, `consume()`, `positionChange()`, `scrollDelta`); `onPointerEvent`'s users in the samples and tests migrated.
- [x] `Modifier.pointerInput(keys) { awaitPointerEventScope { } }` with `awaitPointerEvent()` and `awaitFirstDown()`: the block on `RavenDispatcher`, restarted when its keys change and cancelled when its node leaves; the restricted scope resumed inside Raven's callback, so a `consume()` reaches Raven; `withTimeout` and `withTimeoutOrNull` inside it.
- [x] The dispatch rules: every pointer handler on a node sees the event, innermost first, with one consumed flag; a consumed event keeps bubbling while an ancestor node has a pointer handler, and stops at Raven only when none would look at it.
- [x] Claiming the pointer: a per-window pointer dispatcher that captures through `Rwidget_capture_pointer` and hands every other waiting gesture one final consumed event.
- [x] `LocalViewConfiguration`: long press 400 ms, the double-tap window from Raven's click timing, touch slop 8 dp; its timers on `mainClock` in tests.
- [x] `performMouseInput { moveTo, moveBy, press, release, click, doubleClick, longClick, scroll }` in `compose-raven-test`, over `Rwindow_inject_mouse_*`.
- [x] Headless tests: events and their changes, consumption across nodes and on one node, a claim cancelling another gesture, restart on a key change, the long-press timeout on `mainClock`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated.

## Resolution

Built on 2026-12-01.

- **`PointerEvent` in Compose's shape** (`compose-raven-ui`, `input/pointer/PointerEvent.kt`): `changes`, `type`, `buttons` (`PointerButtons`, from `Rwindow_is_mouse_button_down`), `keyboardModifiers` and Compose Desktop's `button`; `PointerInputChange` with `previousUptimeMillis` too, and Compose's helpers (`positionChange`, `changedToDown`/`Up` and their `IgnoreConsumed` forms, `positionChanged`, `isOutOfBounds`). `onPointerEvent` keeps its `(PointerEvent) -> Unit`. `samples/animations`, `samples/editor` and `InputTest` migrated.
- **`pointerInput`** (`PointerInput.kt`): one, two or any number of keys; `PointerInputScope` (`size`, `viewConfiguration`, `awaitPointerEventScope`) and the restricted `AwaitPointerEventScope` (`currentEvent`, `awaitPointerEvent`, `withTimeout`, `withTimeoutOrNull`), with `awaitFirstDown(requireUnconsumed)`. Each `awaitPointerEventScope` block is a restricted coroutine with no dispatcher, resumed in place inside Raven's callback, as Compose does; the `pointerInput` coroutine starts undispatched on the widget's first event, which it receives, in a supervisor scope of the host (a failure reports, and doesn't cancel the composition). Timeouts wait on the frame clock against the host's time, the frame time under a fixed step, so `mainClock` drives them.
- **Dispatch** (`PointerDispatcher.kt`, `RavenNode`): one dispatcher per host builds each Raven event once, at the first widget's callback, recognising the same event bubbling by its address, type and target and by the widget being an ancestor of the one before; each node gets the shared changes in its own coordinates. Pointer handlers (`PointerHandlerElement`: listeners and suspending elements) run innermost first; key and focus elements keep "first to consume wins". A consumed event goes on while an ancestor node has a pointer handler. Coroutines are kept while an element of the same class and keys stands in their place, and cancelled when it doesn't or the node is released.
- **Claiming**: `claimPointer()` (`@InternalComposeRavenApi`) captures through `Rwidget_capture_pointer` and hands each other gesture that saw the press one final consumed event.
- **`ViewConfiguration` and `LocalViewConfiguration`** (`platform`): 400 ms long press, 400 ms double tap (Raven's double-click time), 40 ms minimum, 8 dp slop; `pointerInput`'s scope always has the default, as the chain isn't composed.
- **`clickable` and `combinedClickable`** now run as a `pointerInput` tap: a primary press nothing consumed, released over the widget; an Exit or a consumed move cancels. They read their latest callbacks through `currentElement`, restarting only when `enabled` changes. `ContextMenuArea` is a pointer listener that respects consumption. `detectTapGestures` and `onLongClick` come with [Gestures: tap and drag detectors, draggable, and clickable on taps](../0320-gestures-tap-and-drag-detectors.md).
- **`performMouseInput`** in `compose-raven-test`: `moveTo`, `moveBy` (with `delayMillis`, 0 by default), `press`, `release`, `exit`, `scroll`, `advanceEventTime`, `center`, `currentPosition`, `viewConfiguration`, with `MouseButton` and `ScrollWheel`, and the `click`, `rightClick`, `doubleClick` and `longClick` helpers.
- **Tests**: `PointerInputTest` (8): events and their changes, every button reaching a gesture, a consumed press still reaching the ancestors' gestures (`requireUnconsumed = false`), handlers on one node innermost first, a claim cancelling the outer gesture and keeping moves far outside, restart on a key change and cancellation when the node leaves, the timeout on the test clock (`longClick` too), and a release outside cancelling a click. Every module's `macosArm64Test` passes.
- Spec section 7 updated (the helpers, `PointerButtons`, no `Density`, one dispatcher per host, the test API); `api-coverage.md` refreshed (907 of 1,729).
