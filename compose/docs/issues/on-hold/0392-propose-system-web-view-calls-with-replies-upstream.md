---
status: on-hold
---

# Propose system web view calls with replies upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: system web view calls with replies](../archive/0391-raven-system-web-view-calls-with-replies.md) built in commit `6725af8` (spec section 11, change 34), so any application can answer its pages. It doesn't mention compose-raven. Planned in [Widget extras: web view extras](../archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: system web view calls with replies](../archive/0391-raven-system-web-view-calls-with-replies.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the scripts and changes in `src/widgets/system_web_view.c`, `src/platform/apple/webkit_web_view.m` and `src/platform/win32/win32_web_view.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
