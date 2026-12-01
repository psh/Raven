---
status: open
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: null
---

# Touch and pen: pointers from Raven's fingers

## Question

How touch reaches Compose's `pointerInput`, given [Touch and pen: what Raven offers and how Compose shapes it](archive/0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`). Either ride on Raven's mouse emulation, which gives one pointer and no `PointerType`, or use Raven's typed touch callbacks, which give several fingers with ids, each bound to the widget it came down on and taken only at its down. If the callbacks, decide what claiming a finger *after* the slop needs (a Raven change, since a finger nobody takes has already become a pan or a mouse). Also decide how [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md)'s single capture per window, consumption across nodes and `PointerInputChange` (`id`, `type` Touch/Stylus/Eraser, `pressure`) grow to several pointers, how Raven's built-in scrolling under a finger meets Compose's scrollables, the test injection (`performTouchInput` over `Rwindow_inject_touch`), and whether touch is proved by headless tests only, since no desktop runner has a touch screen.
