---
status: open
---

# PdfView: find

Search a `PdfView`'s document from `PdfViewState`. Spec: [8: PdfView](../spec.md#pdfview-phase-5), section 10's [samples/pdf](../spec.md#samplespdf-phase-5) and section 12. Planned in [Widget extras: search in a PDF](archive/0304-widget-extras-search-in-a-pdf.md).

**Depends on:** [Raven: find in a PDF view](archive/0385-raven-find-in-a-pdf-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `suspend fun find(query, matchCase = false, wholeWord = false)` over change 32, scrolling to the first match at or after `currentPage`; observable `matchCount` and `currentMatch` (-1 for none); `suspend fun nextMatch()` and `previousMatch()`, wrapping round; `clearFind()`. A new source clears the matches; the query isn't saved with the state.
- [ ] `samples/pdf`'s find field: the match count, Previous and Next.
- [ ] Headless tests of `find`, `nextMatch` and `previousMatch` wrapping, `clearFind`, and a new source clearing them, returning early without PDFium.
- [ ] The spec's sections checked against what was built, and `api-coverage.md`'s PdfView row.
