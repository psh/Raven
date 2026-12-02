---
status: open
---

# PdfView: links, outline, page labels and metadata

Bind change 33: links, the outline, page labels and the document's information. Spec: [8: PdfView](../spec.md#pdfview-phase-5), section 10's [samples/pdf](../spec.md#samplespdf-phase-5) and section 12. Planned in [Widget extras: links, outline and labels in a PDF](archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md).

**Depends on:** [Raven: PDF view links, outline, page labels and metadata](archive/0388-raven-pdf-view-links-outline-page-labels-and-metadata.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `PdfView(…, onLinkClick: ((String) -> Unit)? = null)`, as `MarkdownText` has: `null` opens it through `LocalUriHandler`; links inside the document never reach it.
- [ ] `PdfViewState.outline: List<PdfOutlineItem>`, `PdfOutlineItem(title, page, children)` rebuilt into a tree from the depths, read on load; `suspend fun scrollTo(item)`.
- [ ] `pageLabel(page): String`, falling back to `"${page + 1}"`; observable `metadata: PdfMetadata(author, subject, keywords, creator, producer, created: Instant?, modified: Instant?)`, PDF dates parsed into kotlinx-datetime `Instant`s, null when absent or unreadable.
- [ ] A bundled "manual" PDF, made once with an outside tool (an outline, links both ways, roman front-matter labels, information), in `samples/pdf` and as the tests' fixture; the sample picks between "Invoice" and "Manual", shows an outline sidebar (`TreeView`) and "Page *label* of *count*", and opens the manual's web link through `LocalUriHandler`.
- [ ] Headless tests: `outline`, labels and metadata read from the manual (returning early without PDFium), and Raven's link callback sent as its callback reaching `onLinkClick`.
- [ ] The spec's sections checked against what was built, and `api-coverage.md`'s PdfView row.
