---
status: open
---

# Raven: find in a PDF view

Find text in a PdfView's document and highlight the matches, through PDFium's own find. Raven gives only a page's text today. Spec: [11: change 32](../spec.md#11-required-raven-changes). Planned in [Widget extras: search in a PDF](archive/0304-widget-extras-search-in-a-pdf.md).

**Depends on:** [Plot: PlotSeriesData and controlled series visibility](archive/0384-plot-plotseriesdata-and-controlled-series-visibility.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `RPdfFindFlags` (`R_PDF_FIND_MATCH_CASE`, `R_PDF_FIND_WHOLE_WORD`), `Rpdf_view_find(view, text, flags)` (every page, synchronously; every match highlighted; returns the count; `""` or NULL clears), `Rpdf_view_get_match_count`, `Rpdf_view_set_current_match(view, index)` (scrolled into view, drawn stronger; -1 for none), `Rpdf_view_get_current_match` and `Rpdf_view_get_match_page`, in `raven_controls.h`.
- [ ] PDFium's `FPDFText_FindStart`, `FindNext`, `GetSchResultIndex`, `GetSchCount`, `FindClose`, `CountRects` and `GetRect` loaded with the other symbols; the matches drawn in the theme's selection colour, translucent, the current one in the accent colour.
- [ ] A new document, or closing it, clears the matches. No find bar, and Ctrl+F not taken.
- [ ] A C test over a fixture PDF (counts, flags, the current match's page, clearing), skipped without PDFium.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 32 marked made.
