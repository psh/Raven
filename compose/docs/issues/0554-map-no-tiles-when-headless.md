---
status: open
---

# Map: no tiles when headless

Run headless (`RAVEN_HEADLESS=1 RAVEN_BACKEND=metal RAVEN_SNAP=out.png`), `samples/map` draws its
markers but none of its tiles, though the tiles draw in a real window. Found by
[Docs: screenshots of the samples](archive/0540-docs-screenshots-of-the-samples.md); the cause isn't
known. Find it (the tile source's timing against the headless fixed clock and frame cap, or something
the headless backend lacks) and fix it, so the map sample can be captured for the docs and tested
headless.
