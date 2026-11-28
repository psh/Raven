---
status: closed
---

# Raven: PDF view zoom callback

Add `Rpdf_view_set_zoom_changed_callback` to Raven, so `PdfViewState`'s zoom and fit follow the
user and a fit's resize. Spec: [11: change 16](../../spec.md#11-required-raven-changes). Planned in [Documents: PdfView](0247-documents-pdfview.md).

**Depends on:** [samples/charts](0262-samples-charts.md), the ticket before it in phase 5's
implementation sequence.

## Deliverables

- [x] `RPdfZoomChangedCallback(view, zoom, fit, user_data)` and the setter in `raven_controls.h`, documented: called for the user's zoom and fit, and a fit's zoom after a resize; not for `Rpdf_view_set_zoom` or `Rpdf_view_set_fit`.
- [x] A C test, run where PDFium is (skipped without it, as `test_pdf` is): Ctrl + wheel, Ctrl + 0, a resize under `Width`, and the app's own calls not reported.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 16 marked made.

## Resolution

Built on 2026-11-28, in commit `12d9ac8`.

- **`raven_controls.h`** gains `RPdfZoomChangedCallback(view, zoom, fit, user_data)` and
  `Rpdf_view_set_zoom_changed_callback`. `zoom` and `fit` are those the view has now.
- **`pdf_view.c`** reports:
  - the user's zoom from `rvn_pdf_user_zoom` (Ctrl + wheel, Ctrl + = and -, a pinch), when the
    zoom changed or the fit was left for None;
  - the user's fit (Ctrl + 0) from the layout that gives its zoom, whether the zoom changed or
    not, so a fit picked at the zoom it gives is still told;
  - a fit's new zoom from the layout, when the view was resized or a document shown.

  `Rpdf_view_set_zoom` and `Rpdf_view_set_fit` mark the next layout as the application's own,
  so its zoom isn't reported. Raven's update loop already allows callbacks from the layout.
- **Also reported, beyond the plan**: a document shown under a fit, since its zoom is the fit's
  and an app binding the zoom wants it.
- **`test_zoom_callback`** in `tests/test_pdf.c` checks: a document shown; the app's zoom and two
  fits not reported; a resize under Width, of the window, as the box gives the view its width;
  Ctrl + wheel; a resize under None, not reported; Ctrl + =; Ctrl + 0 twice, the second at the
  same zoom; and no callback.
- **PDFium**: it isn't on this machine, so the test was run against PDFium 160.0.8179 from
  pdfium-binaries, downloaded to the session's scratch folder and given through `RAVEN_PDFIUM`.
  All 108 C tests pass with it, `test_pdf` included (102 checks). Without it `test_pdf` is
  skipped, as before.
- **Bindings** are regenerated (20 files), and `bindgen.py --check` passes.
- **`docs/reference.html`** had no PDF view section, as the reference was written before
  upstream's merge brought the widget. It now has one, made from the header's comments: `RPdfFit`,
  `RPdfStatus`, and the 19 functions and callbacks, the new ones included, with the index.
- **Spec** section 11's change 16 is marked made. The upstream proposal is
  [Propose PDF view zoom callback upstream](../on-hold/0264-propose-pdf-view-zoom-callback-upstream.md),
  on hold, with its commit noted.
