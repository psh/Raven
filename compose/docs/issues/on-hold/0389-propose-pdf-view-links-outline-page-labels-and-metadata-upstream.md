---
status: on-hold
---

# Propose the PDF view links, outline, page labels and metadata upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: PDF view links, outline, page labels and metadata](../archive/0388-raven-pdf-view-links-outline-page-labels-and-metadata.md) built in commit `d0dbff9` (spec section 11, change 33), so any application's PdfView follows links and can show a document's outline and page labels. It doesn't mention compose-raven. Planned in [Widget extras: links, outline and labels in a PDF](../archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md).

**Depends on:** [Raven: PDF view links, outline, page labels and metadata](../archive/0388-raven-pdf-view-links-outline-page-labels-and-metadata.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the change in `src/widgets/pdf_view.c`, the test in `tests/test_pdf.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
