---
status: closed
---

# PdfView: links, outline, page labels and metadata

Bind change 33: links, the outline, page labels and the document's information. Spec: [8: PdfView](../spec.md#pdfview-phase-5), section 10's [samples/pdf](../spec.md#samplespdf-phase-5) and section 12. Planned in [Widget extras: links, outline and labels in a PDF](archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md).

**Depends on:** [Raven: PDF view links, outline, page labels and metadata](archive/0388-raven-pdf-view-links-outline-page-labels-and-metadata.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `PdfView(…, onLinkClick: ((String) -> Unit)? = null)`, as `MarkdownText` has: `null` opens it through `LocalUriHandler`; links inside the document never reach it.
- [x] `PdfViewState.outline: List<PdfOutlineItem>`, `PdfOutlineItem(title, page, children)` rebuilt into a tree from the depths, read on load; `suspend fun scrollTo(item)`.
- [x] `pageLabel(page): String`, falling back to `"${page + 1}"`; observable `metadata: PdfMetadata(author, subject, keywords, creator, producer, created: Instant?, modified: Instant?)`, PDF dates parsed into kotlinx-datetime `Instant`s, null when absent or unreadable.
- [x] A bundled "manual" PDF, made once with an outside tool (an outline, links both ways, roman front-matter labels, information), in `samples/pdf` and as the tests' fixture; the sample picks between "Invoice" and "Manual", shows an outline sidebar (`TreeView`) and "Page *label* of *count*", and opens the manual's web link through `LocalUriHandler`.
- [x] Headless tests: `outline`, labels and metadata read from the manual (returning early without PDFium), and Raven's link callback sent as its callback reaching `onLinkClick`.
- [x] The spec's sections checked against what was built, and `api-coverage.md`'s PdfView row.

## Resolution

Built on 2026-12-02, and verified with PDFium (160.0.8193, `RAVEN_PDFIUM`).

- **`PdfView(onLinkClick: ((String) -> Unit)? = null)`** over `PdfLinkClicked` (Raven's link callback, always set): the app's lambda, or with none `LocalUriHandler` for http, https and mailto; links inside the document go to their place in Raven and never reach it.
- **`PdfViewState.outline: List<PdfOutlineItem>`**, `PdfOutlineItem(title, page, children)` rebuilt into a tree from Raven's depths when a document loads; **`scrollTo(item)`** (`Rpdf_view_show_outline_item`).
- **`pageLabel(page)`**, the document's label or the number from 1; observable **`metadata: PdfMetadata(author, subject, keywords, creator, producer, created, modified)`**, the dates `kotlin.time.Instant`s (kotlinx-datetime 0.8's) parsed from PDF dates (`parsePdfDate`), null when absent or unreadable.
- **The manual**: `tools/pdf-manual.py` (the repository's own writer, beside `pdf-fixtures.py`: no word processor was at hand) writes five pages (i, ii, then 1 to 3), an outline of three chapters and a section, links from the contents to each chapter and one to a web page, and full information with both dates, into `ManualPdf.kt` for `samples/pdf` and the foundation tests.
- **`samples/pdf`**: an Invoice / Manual picker, an outline sidebar (`TreeView`, an item chosen scrolling there), "Page *label* of *count*"; the manual's web link opens through `LocalUriHandler`.
- **Tests**: `PdfOutlineTest` (3): PDF dates; the manual's outline tree, labels, information and `scrollTo`; a link inside going to its page and the web link reaching `onLinkClick`. `PdfSampleTest.theManualHasItsOutlineAndLabels` (the picker, "Page i of 5", the sidebar choosing the first chapter). All pass with PDFium; without it they return early, and every module's `macosArm64Test` passes. `api-coverage.md`'s PdfView row and numbers updated.
