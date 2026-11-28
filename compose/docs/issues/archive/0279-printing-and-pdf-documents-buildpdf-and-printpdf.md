---
status: closed
---

# Printing and PDF documents: buildPdf and printPdf

Write PDFs with `buildPdf { page { } }` over `Rpdf_document_*`, print them with `suspend printPdf`,
and print a `PdfView` with `PdfViewState.print`. Spec:
[8: Printing and PDF documents](../../spec.md#printing-and-pdf-documents-phase-5) and section 12.
Planned in [Printing and PDF documents: what Kotlin exposes](0252-printing-and-pdf-documents-what-kotlin-exposes.md).

**Depends on:** [samples/map](0275-samples-map.md), the ticket before it in phase 5's implementation
sequence (batch nine's tickets, once filed, follow batch ten's).

## Deliverables

- [x] `buildPdf(title, author, subject) { page(width, height) { } }: ByteArray` and the page scope: colours, line width, rect, ellipse, line, fonts (`PdfFont.Sans`, `.Mono`, `addFont`), text, paragraph, measureText, lineHeight, image, window.
- [x] `suspend printPdf(source, title, printer, copies, dialog, output, password): Boolean` over `Rpdf_print` and `Rpdf_print_file` through `awaitNativeDialog`.
- [x] `PdfViewState.print(...)` over `Rpdf_view_print`.
- [x] Headless tests: the bytes of a built document, its text read back where PDFium is, `printPdf` to an `output` file without a dialog.
- [ ] By hand on macOS, recorded here: whether Compose keeps drawing behind the print panel, and what to do if it doesn't. *Moved to [samples/pdf](0280-samples-pdf.md), whose Print... opens the panel; done there.*
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the PdfView row, `raven_controls.h`'s numbers).

## Resolution

Built on 2026-11-28.

- **foundation's `PdfDocument.kt`**:
  - `buildPdf(title, author, subject) { }` creates Raven's document, runs the block, and returns
    `Rpdf_document_save_memory`'s bytes. The document is always deleted.
  - The document scope's `page(width, height) { }` (A4 by default) and `addFont(bytes): PdfFont`.
  - The page scope:
    - `fillColor`, `strokeColor` and `lineWidth`;
    - `rect` (with `radius`), `ellipse` and `line`, each filled and/or outlined;
    - `font(font, size, bold, italic, underline)`;
    - `text`, which gives the x where it ends, and `paragraph`, which gives the y under it;
    - `measureText` and `lineHeight`;
    - `image` of RGBA pixels, or of an image file's bytes;
    - `window`, the active window captured.

    Both scopes are a DSL marker's.
  - `printPdf(source, title, printer, copies, dialog, output, password)` runs `Rpdf_print` (bytes)
    or `Rpdf_print_file` (a file) through `awaitNativeDialog`, the description's strings held for
    the call.
  - `PdfViewState.print(title, printer, copies, dialog, output)` is false without a loaded document.
- **Changes from the plan, in the spec**:
  - `image` takes pixels or encoded bytes, not an `ImageBitmap`: a bitmap is a GPU texture Raven
    can't read back.
  - `font` takes `underline` as well.
- **Around it**:
  - ui gains the internal `activeWindow()`, the lookup `awaitNativeDialog` already did, for
    `window` too.
  - `raven.def` adds `Rpdf_print` and `Rpdf_document_add_font` to `noStringConversion`, as their
    data is binary.
- **`PdfDocumentTest`** (4) checks:
  - a two-page invoice's bytes: `%PDF-`, two pages, its information;
  - what each drawing call gives back;
  - the size checks of `image` and `page`;
  - with PDFium, the invoice read back through a `PdfView`: title, pages, text, a US Letter
    page's size;
  - `printPdf` with `dialog = false` writing a PDF to an `output` file;
  - `PdfViewState.print` false with nothing shown and, with PDFium, printing what it shows to a
    file.

  It passes with PDFium and without (the PDFium parts saying so). ui and foundation together are
  590 tests, all passing.
- **Not done here**: the by-hand check of macOS's print panel, moved to `samples/pdf`.
- **`api-coverage.md`**: the PdfView row's writing and printing built; 768 of 1,709 functions
  (44%). Saving to a file and fonts from a file are left out: the bytes stand for them.
