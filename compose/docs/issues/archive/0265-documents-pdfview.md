---
status: closed
---

# Documents: PdfView

Bind Raven's PdfView as `PdfView(source, state, password)` with a `PdfViewState`. Spec:
[8: PdfView](../../spec.md#pdfview-phase-5) and section 12. Planned in [Documents: PdfView](0247-documents-pdfview.md).

**Depends on:** [Raven: PDF view zoom callback](0263-raven-pdf-view-zoom-callback.md).

## Deliverables

- [x] `PdfView(source, modifier, state, password)` over `Rpdf_view_*`: `PdfSource.File` and `.Bytes`, reloading on a changed source.
- [x] `PdfViewState`, saveable: `currentPage`, `pageCount`, `title`, `status`, `scrollToPage`, `fit` and `zoom` over the zoom callback, `pageSize`, `pageText`; the page put back after a load, a new source at page 0.
- [x] `PdfStatus` and the password flow.
- [x] Headless tests: `NoPdfium` always; with PDFium (returning early without it): a file and bytes, a password, the page and the zoom followed and set, a reload.
- [x] The XML translator's `<PdfView>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the PdfView row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui's `PdfBinding.kt`**: `PdfPageChanged` and `PdfZoomChanged`, over Raven's page callback and
  0263's zoom callback.
- **foundation's `PdfView.kt`**:
  - `PdfSource.File(path)`, compared by its path, and `PdfSource.Bytes(bytes)`, compared by the
    array; `PdfFit` and `PdfStatus`.
  - `PdfViewState(initialPage, fit, zoom)` with `rememberPdfViewState`, saving the page, the fit
    and the zoom. Its page, zoom and fit follow the callbacks and are read again as each frame
    settles, which covers a fit the app sets: Raven lays out its zoom as the frame is drawn and
    reports none of the app's own, so `zoom` catches up a frame later.
  - Setting `fit` or `zoom` goes to Raven at once, a zoom making the fit `None`; before the view
    is there, they are applied as it attaches.
  - `scrollToPage` clamps to the pages and waits for a document.
  - `pageSize` is in dp at 96 units per inch; `pageText` reads Raven's page text.
  - A changed source or password loads again. The first load and a reload of the same source put
    the page back; a different source starts at page 0, keeping the zoom and the fit. A null
    source closes the document.
  - A state given to a second view logs an error, as the scroll states do, and isn't loaded into it.
- **`raven.def`** gains `noStringConversion = Rpdf_view_load_memory`. Kotlin/Native would
  otherwise pass a PDF's bytes as a `String`. The password goes as a C string as well.
- **compose-raven-test** gains `RavenTestScope.takeRavenErrors()` (internal API), for a test that
  expects Raven to log an error: here, a document it can't read.
- **`PdfViewTest`** (6) uses two documents written by `compose/tools/pdf-fixtures.py` into
  `PdfFixtures.kt`: three plain pages, and two pages encrypted with the standard security handler
  (RC4 40-bit, user password `secret`). It checks:
  - without PDFium, the `NoPdfium` status (with PDFium, `Loaded`);
  - bytes, then a file, then bytes that aren't a PDF (`Unreadable`, Raven's one error taken), then
    no source;
  - the locked document: `NeedsPassword`, still so with a wrong password, `Loaded` with the right
    one;
  - the page: an initial page put back after the load, `scrollToPage` clamped, End followed, kept
    over a reload of the same source, and a different source at page 0;
  - the zoom and the fit: the fit's zoom, Ctrl + = followed (the fit `None`), the app's fit and
    zoom, and both kept over a different source;
  - the saver.
- **Two runs**: with PDFium 160.0.8179 through `RAVEN_PDFIUM`, all 6 run (Gradle passes the
  variable on to the test). Without it, a fresh daemon with the variable unset, the four document
  tests say they are skipped and return early. Foundation, xml and test together are 493 tests,
  all passing.
- **The XML translator**: `<PdfView>` (and `<PdfViewer>`) becomes `PdfView(PdfSource.File(...))`,
  with a `rememberPdfViewState` for `Page` (from 1 in the XML, from 0 in the state), `Fit` and
  `Zoom` (making the fit `None`), and `password`. Without `Source`, the app gives the document.
  Raven's `examples/pdf` now translates to a `PdfView`.
- **`api-coverage.md`**: the PdfView row built; 682 of 1,709 functions (39%), 49 of 58 widget
  types.
