---
status: closed
---

# Printing: PrintResult

Return what became of a print, over change 38. Spec: [8: Printing and PDF documents](../spec.md#printing-and-pdf-documents-phase-5), section 10's [samples/pdf](../spec.md#samplespdf-phase-5) and section 12. Planned in [Widget extras: printing's result](archive/0307-widget-extras-printings-result.md).

**Depends on:** [Raven: a print's result](archive/0401-raven-a-prints-result.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `sealed interface PrintResult { Sent; Cancelled; Failed(message) }`, returned by `printPdf` and `PdfViewState.print` instead of a `Boolean`: `Sent` once handed to the print system; `Failed` with Raven's error detail; `PdfViewState.print` with nothing loaded `Failed("no document")`.
- [x] `samples/pdf` showing the result under its toolbar: "Sent to the printer", "Printing cancelled" or "Couldn't print: …".
- [x] `PdfDocumentTest` updated: `dialog = false` to an `output` file `Sent`, bytes that aren't a PDF `Failed`, nothing loaded `Failed("no document")`.
- [x] The spec's sections checked against what was built, and `api-coverage.md`'s PdfView row; batch 17 checked as proved by `samples/plot`, `samples/pdf`, `samples/web-view` and `samples/studio`.

## Resolution

Built on 2026-12-02.

- **`sealed interface PrintResult { Sent; Cancelled; Failed(message) }`** in foundation's `PdfDocument.kt`, returned by `printPdf` and `PdfViewState.print` instead of a `Boolean`: read after each print from `Rpdf_print_get_last_result`, a failure's message from `Rerror_get_last` ("the document could not be printed" without one). `PdfViewState.print` with nothing loaded: `Failed("no document")`. Empty bytes now go to `Rpdf_print`, which says they aren't a PDF.
- **`samples/pdf`**: how the last print ended, beside the find bar under the toolbar: "Sent to the printer", "Printing cancelled" or "Couldn't print: …" (`printText`, tested in `PdfSampleTest`).
- **Tests**: `PdfDocumentTest`: `dialog = false` to an `output` file `Sent`; bytes that aren't a PDF `Failed` with Raven's reason; a `PdfView` with nothing loaded `Failed("no document")`, then `Sent` once a document shows. Run with PDFium (`RAVEN_PDFIUM`, no skip). Every module's `macosArm64Test` passes.
- **Docs**: the spec's printing section (the returns, an *As built* note), `api-coverage.md`'s PdfView row and numbers, and the roadmap's batch 17: proved by `samples/plot`, `samples/pdf`, `samples/web-view` and `samples/studio`, each built and tested with its extras.

**Not checked by hand**: a Cancel in a real print dialog (no one at the screen here).
