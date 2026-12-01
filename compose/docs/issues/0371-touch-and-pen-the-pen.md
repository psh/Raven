---
status: open
wayfinder: grilling
parent: 0287
blocked_by: [0368]
assignee: null
---

# Touch and pen: the pen

## Question

What the pen offers in Compose terms: `PointerType.Stylus`/`Eraser` and `pressure`, which Compose has, and whether Raven's tilt, rotation and barrel buttons are exposed beyond Compose's API (Compose has no tilt). Also covers the platform gaps: no pen events on iOS and Android (Apple Pencil and Android styluses arrive as fingers; Android doesn't check the tool type), and the apparent Raven bug where, on X11 and macOS, taking a stroke doesn't stop the mouse events. Decide which of these are Raven changes and which are port gaps. From [Touch and pen: what Raven offers and how Compose shapes it](archive/0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`).
