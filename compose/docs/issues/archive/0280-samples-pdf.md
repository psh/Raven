---
status: closed
---

# samples/pdf

Port Raven's `examples/pdf`. Spec: [10: samples/pdf](../../spec.md#samplespdf-phase-5). Planned in [Printing and PDF documents: what Kotlin exposes](0252-printing-and-pdf-documents-what-kotlin-exposes.md).

**Depends on:** [Printing and PDF documents: buildPdf and printPdf](0279-printing-and-pdf-documents-buildpdf-and-printpdf.md).

## Deliverables

- [x] `samples/pdf`: the invoice written with `buildPdf` and shown, Open... and Save..., Print..., Previous and Next with "Page N of M", zoom with its percentage, the fit, the title.
- [x] A headless test checking each control (those needing PDFium returning early without it).
- [x] No port gaps; the roadmap's sample table and `api-coverage.md` updated.
- [x] By hand on macOS, carried from [0279](0279-printing-and-pdf-documents-buildpdf-and-printpdf.md): Print... opens the print panel; whether Compose keeps drawing behind it, and what to do if it doesn't.

## Resolution

Built on 2026-11-28, in commit `2450391`.

- **`samples/pdf`** (`PdfApp`, `PdfSample`, `launch-pdf`):
  - **The documents**: the C example's invoice of three pages (the bill and its table, a chart of
    the year, the terms in Roboto and Roboto Mono), written with `buildPdf`; or the file given as
    the argument.
  - **The bar**:
    - Open... and Save..., through foundation's file dialogs (Open reads the file's bytes, so Save
      writes what is shown);
    - Print..., which is `PdfViewState.print`, or `printPdf` of the bytes without PDFium, as the C
      example falls back;
    - the title;
    - Previous and Next with "Page N of M";
    - − and + with the zoom's percentage;
    - the fit's combo box (Fit width, Fit page, Zoom).
  - A document that needs a password is told in a `messageBox`.
- **`PdfSampleTest`** (4) checks:
  - the invoice's three pages;
  - with PDFium: its title and text, Next and Previous, − and + with the label, and the fit;
  - Save... writing the invoice through the dialog, and Open... showing another file (its title
    and page with PDFium);
  - the labels' wording.

  It passes with PDFium and without, the parts needing pages saying so.
- **By hand on macOS**, with PDFium: Print... opens macOS's print panel. It is app-modal: the
  window behind can't be used while it is up. So there is nothing for Compose to keep drawing for
  the user, and the window stays shown behind the panel. Nothing to change.
- **No port gaps.** The README lists the sample and its launcher, and the roadmap's table marks
  `pdf` built, with batch ten. `api-coverage.md`'s PdfView row names the sample.
