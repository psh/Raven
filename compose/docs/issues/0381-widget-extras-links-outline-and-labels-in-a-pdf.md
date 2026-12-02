---
status: open
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: null
---

# Widget extras: links, outline and labels in a PDF

## Question

How `PdfView` exposes more of what PDFium already reads, which needs a fork change in Raven's PdfView:

- **Links.** A click on a link does nothing today. Which links Raven follows itself (destinations inside the document), how a web link reaches the app (a callback, then `LocalUriHandler` or a `PdfView` parameter), and whether the pointer changes over a link.
- **The outline.** The document's bookmarks as a tree on `PdfViewState` (title, page, children), for an app's own sidebar.
- **Page labels.** Printed page names (`pageLabel(page)`), so "Page x of y" matches the page.
- **More metadata.** Author, subject, keywords and dates beside `title`.

This covers the Raven API (`FPDFLink_*`, `FPDFAction_*`, `FPDFBookmark_*`, `FPDF_GetPageLabel`, `FPDF_GetMetaText`), the state's side of it, and how it is proved. It was raised after [Widget extras: search in a PDF](archive/0304-widget-extras-search-in-a-pdf.md), on the same view.
