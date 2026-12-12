---
status: on-hold
---

# Propose a focusable getter upstream

> **On hold (2026-12-12).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Focus: moveFocus and focusProperties](../archive/0469-focus-movefocus-and-focusproperties.md)
needed from Raven (spec section 11, change 50): `Rwidget_is_focusable`, the getter beside
`Rwidget_set_focusable`, so an application that turns a widget's focus off can give it back what
its type had. It doesn't mention compose-raven. Nothing changes for an application.

**Depends on:** [Focus: moveFocus and focusProperties](../archive/0469-focus-movefocus-and-focusproperties.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the header, `widget.c`, the C check, the
      reference's entry, and the bindings regenerated against upstream's headers.
