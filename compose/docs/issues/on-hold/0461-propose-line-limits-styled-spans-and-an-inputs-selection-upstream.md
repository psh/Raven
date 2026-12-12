---
status: on-hold
---

# Propose line limits, styled spans and an input's selection upstream

> **On hold (2026-12-10).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: line limits, styled spans and an input's selection](../archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md)
builds (spec section 11, change 42), so any application can cut a label short with an ellipsis,
style ranges of its text, and keep a text input's caret when it rewrites the text. It doesn't
mention compose-raven.

**Depends on:** [Raven: line limits, styled spans and an input's selection](../archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the changes in
      `src/widgets/label.c`, `markdown.c` and `text_input.c`, the XML attributes, the C tests,
      the reference's entries, and the bindings regenerated against upstream's headers.
