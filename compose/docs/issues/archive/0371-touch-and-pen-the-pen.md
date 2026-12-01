---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0368]
assignee: Paul Hawke
---

# Touch and pen: the pen

## Question

What the pen offers in Compose terms: `PointerType.Stylus`/`Eraser` and `pressure`, which Compose has, and whether Raven's tilt, rotation and barrel buttons are exposed beyond Compose's API (Compose has no tilt). Also covers the platform gaps: no pen events on iOS and Android (Apple Pencil and Android styluses arrive as fingers; Android doesn't check the tool type), and the apparent Raven bug where, on X11 and macOS, taking a stroke doesn't stop the mouse events. Decide which of these are Raven changes and which are port gaps. From [Touch and pen: what Raven offers and how Compose shapes it](0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`).

## Resolution

- **The fork change grows.** [Touch and pen: pointers from Raven's fingers](0368-touch-and-pen-pointers-from-ravens-fingers.md)'s `REvent.pointer_type` gains `R_POINTER_ERASER`. `REvent` also gains `pressure` (0 to 1 for a pen or a finger, 1 for a mouse), and `tilt_x`, `tilt_y` (degrees) and `rotation` (0 for anything but a pen), set on the mouse events Raven emulates from the pen. It stays one fork change, with one C test.
- **Compose's side**: `PointerInputChange.pressure` and `type == Stylus` or `Eraser` become real. A hovering pen arrives as Move events with `pressed = false` and `type == Stylus`. The pen rides on Raven's mouse emulation, as fingers do, and its barrel button stays the right button.
- **Beyond Compose, as compose-raven extras**: `PointerInputChange.penTilt: Offset?` (degrees, x toward the right and y toward the user) and `penRotation: Float?`, null for anything but a pen. Compose has no tilt, but drawing apps want it, and Raven has it. The pen's second barrel button arrives as `PointerButton.Tertiary`.
- **Out of scope**: the pen on iOS and Android, where Raven delivers Apple Pencil and Android styluses as fingers with no tilt. compose-raven targets macOS, Linux and Windows.
- **Raven's pen on X11 and macOS**: there, taking a stroke or turning `Pen.Mouse` off doesn't stop the mouse events, against `raven_touch.h`. compose-raven never does either, so batch 16 doesn't need the fix. It is kept as [Propose fixing pen mouse emulation on X11 and macOS](../on-hold/0372-propose-fixing-pen-mouse-emulation-on-x11-and-macos.md).
- **Tests**: `performPenInput { down(position, pressure, tilt), moveTo(position, pressure, tilt), up(), hover(position), eraser = true }` over `Rwindow_inject_pen`.
- **Batch 16's proof**: a new sample, **`samples/sketch`**, a drawing canvas:
  - stroke width follows the pen's pressure, tilt shades the stroke, and the eraser erases;
  - the canvas is `transformable` (pinch, trackpad pinch, Ctrl+scroll), from [Touch and pen: transform gestures](0369-touch-and-pen-transform-gestures.md);
  - a long press on a stroke opens a menu with "Delete", from [Touch and pen: long press](0370-touch-and-pen-long-press.md);
  - a finger draws as well.

  Headless tests drive it with `performTouchInput`, `performTrackpadInput` and `performPenInput`, and a pen on macOS, Windows or Linux tries it for real. Batch 16 has two fork changes: the pointer data in `REvent`, and the long press that drags.
