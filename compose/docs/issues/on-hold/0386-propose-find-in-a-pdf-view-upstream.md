---
status: on-hold
---

# Propose find in a PDF view upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: find in a PDF view](../archive/0385-raven-find-in-a-pdf-view.md) built in commits `bca316c` and `bc7f3a2` (spec section 11, change 32), so any application can search the document a PdfView shows. It doesn't mention compose-raven. Planned in [Widget extras: search in a PDF](../archive/0304-widget-extras-search-in-a-pdf.md).

**Depends on:** [Raven: find in a PDF view](../archive/0385-raven-find-in-a-pdf-view.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the change in `src/widgets/pdf_view.c`, the test in `tests/test_pdf.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
