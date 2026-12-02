---
status: closed
---

# PdfView: find

Search a `PdfView`'s document from `PdfViewState`. Spec: [8: PdfView](../spec.md#pdfview-phase-5), section 10's [samples/pdf](../spec.md#samplespdf-phase-5) and section 12. Planned in [Widget extras: search in a PDF](archive/0304-widget-extras-search-in-a-pdf.md).

**Depends on:** [Raven: find in a PDF view](archive/0385-raven-find-in-a-pdf-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `suspend fun find(query, matchCase = false, wholeWord = false)` over change 32, scrolling to the first match at or after `currentPage`; observable `matchCount` and `currentMatch` (-1 for none); `suspend fun nextMatch()` and `previousMatch()`, wrapping round; `clearFind()`. A new source clears the matches; the query isn't saved with the state.
- [x] `samples/pdf`'s find field: the match count, Previous and Next.
- [x] Headless tests of `find`, `nextMatch` and `previousMatch` wrapping, `clearFind`, and a new source clearing them, returning early without PDFium.
- [x] The spec's sections checked against what was built, and `api-coverage.md`'s PdfView row.

## Resolution

Built on 2026-12-02.

- **`PdfViewState`**: `suspend find(query, matchCase, wholeWord)` over `Rpdf_view_find`, making the first match at or after `currentPage` current (`Rpdf_view_set_current_match`, which scrolls to it) and following the page; observable `matchCount` and `currentMatch`; `nextMatch()` and `previousMatch()` wrapping round; `clearFind()`. Without a loaded document `find` clears; loading a source clears the matches (Raven forgets them with the document). The query isn't saved.
- **`samples/pdf`**: a find row under the toolbar: a field searching as it is typed, "2 of 5 matches" / "No match", Previous match and Next match.
- **Tests**: `PdfFindTest` (2): without PDFium nothing is found and the calls are safe; with it, "page" over the fixture's pages with the current match after `currentPage`, wrapping both ways, the case flag, `clearFind`, and a new source clearing (returning early here). `PdfSampleTest.theFindFieldCountsAndStepsThroughTheMatches` (`matchText`, and the field: "No match" without PDFium). Every module's `macosArm64Test` passes; `api-coverage.md`'s PdfView row and numbers updated.

**Verified with PDFium** (2026-12-02, PDFium 160.0.8193, `RAVEN_PDFIUM` set): `PdfFindTest`, `PdfViewTest` and `PdfSampleTest` pass with their PDFium halves running; the sample test's query became "Revenue in 2026" (once in the invoice) after "INVOICE" turned out to match four times without the case flag, and it checks the scroll to its page.
