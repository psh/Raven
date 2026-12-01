---
status: on-hold
---

# Propose fixing pen mouse emulation on X11 and macOS

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

`raven_touch.h` says a pen stroke taken by a pen callback (`R_TRUE` on `R_PEN_DOWN`), or a widget with `Pen.Mouse` off (`Rwidget_set_pen_mouse`), doesn't act as a mouse. On X11 and macOS, the platform already turns the pen into the mouse (`pen_native_mouse`), and `rvn_pen` returns after the callbacks (`src/widget/touch.c:865-870`), so the mouse events go on regardless. Propose to Raven's `main` a fix that suppresses the platform's mouse events for a taken stroke or a widget with `Pen.Mouse` off, with a test. compose-raven doesn't depend on it, since it rides on the mouse emulation ([Touch and pen: the pen](../archive/0371-touch-and-pen-the-pen.md)). The finding is on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`, section 2.7.

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the fix in `src/widget/touch.c` and the X11 and Cocoa platforms, and a test in `tests/test_touch.c`.
