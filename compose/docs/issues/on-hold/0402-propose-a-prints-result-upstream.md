---
status: on-hold
---

# Propose a print's result upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: a print's result](../archive/0401-raven-a-prints-result.md) built in commit `9487b42` (spec section 11, change 38), so any application can tell its user whether a print went. It doesn't mention compose-raven. Planned in [Widget extras: printing's result](../archive/0307-widget-extras-printings-result.md).

**Depends on:** [Raven: a print's result](../archive/0401-raven-a-prints-result.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the changes in `src/widgets/pdf_print.c` and `src/platform/cocoa/cocoa_print.m`, the test in `tests/test_pdf_document.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
