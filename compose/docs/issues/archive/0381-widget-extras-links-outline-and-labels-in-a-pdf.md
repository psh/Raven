---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: paul
---

# Widget extras: links, outline and labels in a PDF

## Question

How `PdfView` exposes more of what PDFium already reads, which needs a fork change in Raven's PdfView:

- **Links.** A click on a link does nothing today. Which links Raven follows itself (destinations inside the document), how a web link reaches the app (a callback, then `LocalUriHandler` or a `PdfView` parameter), and whether the pointer changes over a link.
- **The outline.** The document's bookmarks as a tree on `PdfViewState` (title, page, children), for an app's own sidebar.
- **Page labels.** Printed page names (`pageLabel(page)`), so "Page x of y" matches the page.
- **More metadata.** Author, subject, keywords and dates beside `title`.

This covers the Raven API (`FPDFLink_*`, `FPDFAction_*`, `FPDFBookmark_*`, `FPDF_GetPageLabel`, `FPDF_GetMetaText`), the state's side of it, and how it is proved. It was raised after [Widget extras: search in a PDF](archive/0304-widget-extras-search-in-a-pdf.md), on the same view.

## Resolution

Resolved on 2026-12-01, with the user, in two rounds. One fork change to Raven's PdfView covers all four, all read through PDFium's own functions (loaded with the others).

- **Links, Raven's side.** A left press and release on a link without moving past the slop is a click; a press that moves still drags the pages. The pointer is `R_CURSOR_HAND` over a link. Links inside the document (GoTo, named destinations) Raven follows itself, scrolling to the destination's exact spot (`FPDFDest_GetLocationInPage`), not just the page top; no back history. Web and mail links go to
  ```c
  typedef void (*RPdfLinkCallback)(Rid view, const char* uri, void* user_data);
  void Rpdf_view_set_link_callback(Rid view, RPdfLinkCallback callback, void* user_data);
  ```
  and without a callback Raven opens http, https and mailto links with `Ropen_url`, as the Markdown label does. Other actions (launching files, JavaScript, named actions) are ignored.
- **`PdfView(…, onLinkClick: ((String) -> Unit)? = null)`**, as `MarkdownText` has: `null` opens the link through `LocalUriHandler`. Links inside the document never reach it.
- **The outline in C**, flattened depth first so it binds without handles:
  ```c
  int         Rpdf_view_get_outline_count(Rid view);
  const char* Rpdf_view_get_outline_title(Rid view, int item);  /* valid until the next call */
  int         Rpdf_view_get_outline_depth(Rid view, int item);  /* 0 at the top */
  int         Rpdf_view_get_outline_page(Rid view, int item);   /* -1 when it goes nowhere in this document */
  void        Rpdf_view_show_outline_item(Rid view, int item);  /* its exact spot, as an internal link */
  ```
- **`PdfViewState.outline: List<PdfOutlineItem>`**, `PdfOutlineItem(title, page, children)` rebuilt into a tree from the depths, read once a document loads and rebuilt for a new source; `suspend fun scrollTo(item)` goes to its exact spot. The app draws its own sidebar from it.
- **Page labels**: `Rpdf_view_get_page_label(view, page)` (`FPDF_GetPageLabel`), `""` without one; `pageLabel(page): String` falls back to `"${page + 1}"` in Kotlin, so "Page x of y" can always use it.
- **Metadata**: `Rpdf_view_get_metadata(view, key)` for any information key, `""` when missing. Observable `PdfViewState.metadata: PdfMetadata(author, subject, keywords, creator, producer, created: Instant?, modified: Instant?)`, read on load, PDF dates (`D:20261201…+05'00'`) parsed into kotlinx-datetime `Instant`s, null when absent or unreadable. `title` stays where it is.
- **Proof**: Raven's PDF writer sets only a title and an author, so `samples/pdf` gains a bundled "manual" PDF, made once with an outside tool, with an outline, links both ways, roman front-matter labels and metadata. The sample picks between "Invoice" and "Manual", shows an outline sidebar (`TreeView`) and "Page *label* of *count*", and opens the manual's web link through `LocalUriHandler`. Headless tests read `outline`, labels and metadata from the same file (returning early without PDFium) and send Raven's link callback as its callback to reach `onLinkClick`; a C test covers the new calls. Writing links, outlines and labels with `buildPdf` goes to the fog. Batch 17's sample or test app is still chosen in [Widget extras: printing's result](../0307-widget-extras-printings-result.md).
