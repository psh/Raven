---
status: on-hold
---

# Propose the system web view navigation callback upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: system web view navigation callback](../archive/0393-raven-system-web-view-navigation-callback.md) built in commit `677797b` (spec section 11, change 35), so any application can keep its pages to the places it expects. It doesn't mention compose-raven. Planned in [Widget extras: web view extras](../archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: system web view navigation callback](../archive/0393-raven-system-web-view-navigation-callback.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the changes in `src/platform/apple/webkit_web_view.m` and `src/platform/win32/win32_web_view.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
