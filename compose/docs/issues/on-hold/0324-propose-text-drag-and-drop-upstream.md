---
status: on-hold
---

# Propose to Raven's `main`, on its own, text drag and drop upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, dragging a selection out of a text field or editor and dropping text into one. It doesn't mention compose-raven. Split out of [Raven: text widgets drag and drop text](../archive/0323-raven-text-widgets-drag-and-drop-text.md), built in commit `5653a0f` (spec section 11, change 20).

**Depends on:** [Raven: text widgets drag and drop text](../archive/0323-raven-text-widgets-drag-and-drop-text.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the changes in `src/widgets/textedit.c` and the fields that use it, the C test, and the bindings regenerated against upstream's headers.
