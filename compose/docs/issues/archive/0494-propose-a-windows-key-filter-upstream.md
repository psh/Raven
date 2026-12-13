---
status: closed
---

# Propose a window's key filter upstream

> **On hold (2026-12-10).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: a window's key filter](0493-raven-a-windows-key-filter.md)
builds (spec section 11, change 48), so any application can see a key before the focused widget
does (a form's Enter, an app-wide shortcut a text field would eat). It doesn't mention compose-raven.

**Depends on:** [Raven: a window's key filter](0493-raven-a-windows-key-filter.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the header, the change, the C test, the
      reference's entry, and the bindings regenerated against upstream's headers.

## Closed

Not needed: [Raven: a window's key filter](0493-raven-a-windows-key-filter.md) was closed without a Raven change, as Raven's existing `Rwindow_set_event_hook` already sees keys before any widget and consumes them. There is nothing to propose.
