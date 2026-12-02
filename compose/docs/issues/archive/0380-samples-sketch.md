---
status: closed
---

# samples/sketch

A new sample proving batch 16: a drawing canvas. Spec: [10: samples/sketch](../spec.md#samplessketch-phase-5). Planned in [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md).

**Depends on:** [Touch and pen: long press and long-press drags](archive/0379-touch-and-pen-long-press-and-long-press-drags.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `samples/sketch`: strokes drawn by a pen, their width following its pressure and their shade its tilt (`penTilt`); the eraser erasing; a finger drawing too.
- [x] The canvas `transformable`: pinch, trackpad pinch and Ctrl+scroll.
- [x] A long press on a stroke opening a menu with "Delete".
- [x] Headless tests driving it with `performPenInput`, `performTouchInput` and `performTrackpadInput`.

## Resolution

Built on 2026-12-02.

- **`samples/sketch`** (new module, `launch-sketch`, in the README): a page of strokes kept in page units; a pen draws as wide as its pressure (up to 10 units) and as dark as it stands upright (`penTilt`: upright darkest, a lean of 60 degrees or more the lightest); its eraser removes the strokes it touches; a finger draws 5 units wide.
- **The view**: `Modifier.transformable` zooms (25% to 800%) and pans the page with two fingers, a trackpad's pinch and Ctrl with the wheel; the zoom is shown above.
- **Delete**: a `ContextMenuArea` whose items read where the touch long press (a right click) or a right click was, offering "Delete" over a stroke and nothing elsewhere. `ContextMenuArea` gains a `modifier` for its internal Box, so content that fills (the page) has room: a compose-raven extra, noted in the spec.
- **Tests**: `SketchTest` (5): a pen stroke's type, width and shade; the eraser removing one of two strokes; a finger drawing; a touch pinch, a trackpad pinch and Ctrl with the wheel zooming (two fingers drawing nothing); a long press on a stroke offering Delete and one elsewhere nothing. A pen still in range makes Raven ignore fingers (palm rejection), so the test takes it out of reach (`leave()`) before the finger. Every module's `macosArm64Test` passes.
