---
status: closed
---

# Raven: PDF view links, outline, page labels and metadata

Let a PdfView's links be clicked, and read its document's outline, page labels and information, all through PDFium. Spec: [11: change 33](../spec.md#11-required-raven-changes). Planned in [Widget extras: links, outline and labels in a PDF](archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md).

**Depends on:** [PdfView: find](archive/0387-pdfview-find.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Links: a left press and release without passing the slop clicks a link (a press that moves still drags the pages); `R_CURSOR_HAND` over a link; links inside the document followed by Raven to the destination's exact spot (`FPDFDest_GetLocationInPage`); `typedef void (*RPdfLinkCallback)(Rid view, const char* uri, void* user_data)` and `Rpdf_view_set_link_callback`, and without one http, https and mailto links opened with `Ropen_url`, as the Markdown label does. Other actions ignored.
- [x] The outline, flattened depth first: `Rpdf_view_get_outline_count`, `_get_outline_title`, `_get_outline_depth`, `_get_outline_page` (-1 when it goes nowhere in this document) and `Rpdf_view_show_outline_item` (its exact spot).
- [x] `Rpdf_view_get_page_label(view, page)` (`FPDF_GetPageLabel`, `""` without one) and `Rpdf_view_get_metadata(view, key)` (any information key, `""` when missing).
- [x] A C test over a fixture PDF with an outline, links both ways, page labels and information (a link clicked through `Rwindow_inject_*` reaching the callback, an internal one scrolling), skipped without PDFium.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 33 marked made.

## Resolution

Built on 2026-12-02, in commit `d0dbff9`, and verified with PDFium (160.0.8193, `RAVEN_PDFIUM`).

- **Links**: a left press records where it was; a release that didn't pass 4 units follows the link under it (`FPDFLink_GetLinkAtPoint`, its destination or action); a press that moves still drags the pages. The cursor is `R_CURSOR_HAND` over a link (a hover hit test). A destination in the document scrolls to its exact spot (`FPDFDest_GetLocationInPage`: y, and x when the pages are wider than the view); a URI action goes to `RPdfLinkCallback` (`Rpdf_view_set_link_callback`), or without one http, https and mailto open with `Ropen_url`; other actions are ignored.
- **The outline**, read when the document opens (`FPDFBookmark_*`), flattened depth first (bounded at 64 levels and 10,000 items): `Rpdf_view_get_outline_count`, `_title`, `_depth`, `_page` (-1 going nowhere here), `Rpdf_view_show_outline_item`.
- **`Rpdf_view_get_page_label`** (`FPDF_GetPageLabel`) and **`Rpdf_view_get_metadata`** (any information key), "" when missing, valid until the next call. A new document or closing forgets the outline.
- **Test**: `test_links_outline_labels` in `tests/test_pdf.c`, over a fixture written in the test (three pages, an outline of two chapters and a section, a link to the third page and one to a web page, labels i, ii, A-1, information): metadata, labels, the outline and showing its items, a web link clicked reaching the callback, an internal one scrolling to its page, a moving press following nothing, a new document forgetting the outline; and the calls safe without a document. With PDFium all 144 checks pass; all 108 C tests pass; bindings regenerated; the reference gains the entries; compose-raven builds and passes. Spec section 11's change 33 marked made. Upstream proposal: [Propose PDF view links, outline, page labels and metadata upstream](../on-hold/0389-propose-pdf-view-links-outline-page-labels-and-metadata-upstream.md), on hold.
