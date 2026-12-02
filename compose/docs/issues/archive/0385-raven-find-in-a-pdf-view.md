---
status: closed
---

# Raven: find in a PDF view

Find text in a PdfView's document and highlight the matches, through PDFium's own find. Raven gives only a page's text today. Spec: [11: change 32](../spec.md#11-required-raven-changes). Planned in [Widget extras: search in a PDF](archive/0304-widget-extras-search-in-a-pdf.md).

**Depends on:** [Plot: PlotSeriesData and controlled series visibility](archive/0384-plot-plotseriesdata-and-controlled-series-visibility.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `RPdfFindFlags` (`R_PDF_FIND_MATCH_CASE`, `R_PDF_FIND_WHOLE_WORD`), `Rpdf_view_find(view, text, flags)` (every page, synchronously; every match highlighted; returns the count; `""` or NULL clears), `Rpdf_view_get_match_count`, `Rpdf_view_set_current_match(view, index)` (scrolled into view, drawn stronger; -1 for none), `Rpdf_view_get_current_match` and `Rpdf_view_get_match_page`, in `raven_controls.h`.
- [x] PDFium's `FPDFText_FindStart`, `FindNext`, `GetSchResultIndex`, `GetSchCount`, `FindClose`, `CountRects` and `GetRect` loaded with the other symbols; the matches drawn in the theme's selection colour, translucent, the current one in the accent colour.
- [x] A new document, or closing it, clears the matches. No find bar, and Ctrl+F not taken.
- [x] A C test over a fixture PDF (counts, flags, the current match's page, clearing), skipped without PDFium.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 32 marked made.

## Resolution

Built on 2026-12-02, in commit `bca316c`, with the bindings in `bc7f3a2` (the generator needed `RPdfFindFlags` listed as a bitmask; the first commit left the bindings out and failed `bindings_up_to_date`, which the second fixes).

- `RPdfFindFlags` (`R_PDF_FIND_MATCH_CASE`, `R_PDF_FIND_WHOLE_WORD`), `Rpdf_view_find`, `Rpdf_view_get_match_count`, `Rpdf_view_set_current_match`, `Rpdf_view_get_current_match` and `Rpdf_view_get_match_page` in `raven_controls.h`.
- PDFium's `FPDFText_FindStart`, `FindNext`, `GetSchResultIndex`, `GetSchCount`, `FindClose`, `CountRects` and `GetRect` loaded with the other symbols; each match keeps its page and its rectangles in page points; the matches are painted over the pages seen in the selection colour (faded), the current one in the accent colour; setting the current match puts its top a third down the view and updates the page. A new document or closing clears the matches (`rvn_pdf_close`). No find bar; Ctrl+F not taken.
- `tests/test_pdf.c`: without PDFium, nothing found and the calls safe (an out-of-range current match an error); with PDFium, `test_document` finds over the fixture's two pages (a count, the case and whole-word flags, the last match's page and scrolling to it, clearing).

**Not verified here**: this machine has no PDFium (`RAVEN_PDFIUM` unset, no `libpdfium` found), so the PDFium half of the test was skipped: the search, the rectangles' conversion and the painting ran nowhere. It follows PDFium's documented API (`fpdf_text.h`); run `test_pdf` with `RAVEN_PDFIUM` set to confirm it. All 108 C tests pass; compose-raven builds and passes. Spec section 11's change 32 marked made. Upstream proposal: [Propose find in a PDF view upstream](../on-hold/0386-propose-find-in-a-pdf-view-upstream.md), on hold.
