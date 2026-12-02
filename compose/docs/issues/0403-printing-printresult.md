---
status: open
---

# Printing: PrintResult

Return what became of a print, over change 38. Spec: [8: Printing and PDF documents](../spec.md#printing-and-pdf-documents-phase-5), section 10's [samples/pdf](../spec.md#samplespdf-phase-5) and section 12. Planned in [Widget extras: printing's result](archive/0307-widget-extras-printings-result.md).

**Depends on:** [Raven: a print's result](archive/0401-raven-a-prints-result.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `sealed interface PrintResult { Sent; Cancelled; Failed(message) }`, returned by `printPdf` and `PdfViewState.print` instead of a `Boolean`: `Sent` once handed to the print system; `Failed` with Raven's error detail; `PdfViewState.print` with nothing loaded `Failed("no document")`.
- [ ] `samples/pdf` showing the result under its toolbar: "Sent to the printer", "Printing cancelled" or "Couldn't print: …".
- [ ] `PdfDocumentTest` updated: `dialog = false` to an `output` file `Sent`, bytes that aren't a PDF `Failed`, nothing loaded `Failed("no document")`.
- [ ] The spec's sections checked against what was built, and `api-coverage.md`'s PdfView row; batch 17 checked as proved by `samples/plot`, `samples/pdf`, `samples/web-view` and `samples/studio`.
