---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: paul
---

# Widget extras: search in a PDF

## Question

How `PdfView` finds text and highlights the matches, which needs a Raven change (today only a page's text is given): the Raven API for search and highlights, and `PdfViewState`'s side of it (a query, the matches, the current one). From [compose-raven phase 5 widgets](maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified), raised by [Documents: PdfView](archive/0247-documents-pdfview.md).

## Resolution

Resolved on 2026-12-01, with the user, in one round.

- **Built, not ruled out**, though no sample needed it: a PDF viewer without find is a plain gap. `samples/pdf` gains a find field, with the match count and Previous and Next.
- **The search runs in Raven**, through PDFium's find (`FPDFText_FindStart`, `FindNext`, `GetSchResultIndex`, `GetSchCount`, loaded with the other symbols), which already folds case, finds whole words and handles hyphenation. Raven draws the highlights as it paints, from `FPDFText_CountRects` and `GetRect`. Kotlin doesn't search `pageText`, which would need each character's box anyway.
- **Fork change: find in a PdfView.**
  ```c
  typedef enum RPdfFindFlags { R_PDF_FIND_MATCH_CASE = 1 << 0, R_PDF_FIND_WHOLE_WORD = 1 << 1 } RPdfFindFlags;
  int  Rpdf_view_find(Rid view, const char* text, int flags); /* every page; highlights them all; returns the count; "" or NULL clears */
  int  Rpdf_view_get_match_count(Rid view);
  void Rpdf_view_set_current_match(Rid view, int index);     /* scrolls it into view, drawn stronger; -1 for none */
  int  Rpdf_view_get_current_match(Rid view);
  int  Rpdf_view_get_match_page(Rid view, int index);
  ```
  A new document, or closing it, clears the matches. Raven has no find bar and doesn't take Ctrl+F: the field and the keys are the app's. It has a C test over a fixture PDF, skipped without PDFium.
- **Synchronous**: `Rpdf_view_find` walks every page before it returns, which is instant for invoices and reports. An incremental search over idle frames, for a book of a thousand pages, goes to the fog.
- **`PdfViewState`**: `suspend fun find(query, matchCase = false, wholeWord = false)` finds and scrolls to the first match at or after `currentPage`. Observable `matchCount` and `currentMatch` (`-1` for none), `suspend fun nextMatch()` and `previousMatch()` wrapping round, and `clearFind()`. These are calls like `scrollToPage`, not a `query` parameter on `PdfView`. The query isn't saved with the state (the app keeps its field in `rememberSaveable` and finds again), and a new source clears the matches.
- **Colours from Raven's theme**: matches in the selection colour, translucent, and the current one in the accent colour. No parameter.
- **Out of scope: selecting and copying text** in the view, a far larger fork change that search doesn't need. `pageText` already lets an app copy a page.
- **Proof**: headless tests of `find`, `nextMatch` and `previousMatch` wrapping, and `clearFind`, plus a new source clearing them; those of a loaded document return early without PDFium. `samples/pdf`'s find field. Batch 17's sample or test app is still chosen in [Widget extras: printing's result](../0307-widget-extras-printings-result.md).
