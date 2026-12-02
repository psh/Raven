---
status: open
---

# Raven: PDF view links, outline, page labels and metadata

Let a PdfView's links be clicked, and read its document's outline, page labels and information, all through PDFium. Spec: [11: change 33](../spec.md#11-required-raven-changes). Planned in [Widget extras: links, outline and labels in a PDF](archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md).

**Depends on:** [PdfView: find](archive/0387-pdfview-find.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Links: a left press and release without passing the slop clicks a link (a press that moves still drags the pages); `R_CURSOR_HAND` over a link; links inside the document followed by Raven to the destination's exact spot (`FPDFDest_GetLocationInPage`); `typedef void (*RPdfLinkCallback)(Rid view, const char* uri, void* user_data)` and `Rpdf_view_set_link_callback`, and without one http, https and mailto links opened with `Ropen_url`, as the Markdown label does. Other actions ignored.
- [ ] The outline, flattened depth first: `Rpdf_view_get_outline_count`, `_get_outline_title`, `_get_outline_depth`, `_get_outline_page` (-1 when it goes nowhere in this document) and `Rpdf_view_show_outline_item` (its exact spot).
- [ ] `Rpdf_view_get_page_label(view, page)` (`FPDF_GetPageLabel`, `""` without one) and `Rpdf_view_get_metadata(view, key)` (any information key, `""` when missing).
- [ ] A C test over a fixture PDF with an outline, links both ways, page labels and information (a link clicked through `Rwindow_inject_*` reaching the callback, an internal one scrolling), skipped without PDFium.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 33 marked made.
