---
status: on-hold
---

# Propose drawing over a system web view upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: drawing over a system web view](../archive/0395-raven-drawing-over-a-system-web-view.md) built in commit `1242f53` (spec section 11, change 36), so any application's menus and popups show over a web view. It doesn't mention compose-raven. Planned in [Widget extras: web view extras](../archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: drawing over a system web view](../archive/0395-raven-drawing-over-a-system-web-view.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`'s note, the changes in `src/widgets/system_web_view.c`, `src/platform/apple/webkit_web_view.m` and `src/platform/win32/win32_web_view.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
