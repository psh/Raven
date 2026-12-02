---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0381]
assignee: paul
---

# Widget extras: printing's result

## Question

Whether `printPdf` tells a cancelled print from a failed one, which needs each platform's print code in Raven to report it, over [Printing and PDF documents: buildPdf and printPdf](archive/0279-printing-and-pdf-documents-buildpdf-and-printpdf.md): what each platform can know, the Raven change, and the result type. From [compose-raven phase 5 widgets](maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified), raised by [Printing and PDF documents: what Kotlin exposes](archive/0252-printing-and-pdf-documents-what-kotlin-exposes.md).

## Resolution

Resolved on 2026-12-01, with the user, in one round.

- **What each platform can know.** Windows: a false `PrintDlgW` with `CommDlgExtendedError() == 0` is a cancel, anything else no printer. Linux: Raven's printer dialog returns false on a cancel, and `lp`/`lpr`'s exit status tells a failure. macOS: `[NSPrintOperation runOperation]` says `NO` for both, so the panel is split from the operation (below). Everywhere, "printed" can only mean the job was handed to the print system, not that paper came out.
- **Fork change: a print's result.**
  ```c
  typedef enum RPdfPrintResult { R_PDF_PRINT_SENT = 0x05E0, R_PDF_PRINT_CANCELLED, R_PDF_PRINT_FAILED } RPdfPrintResult;
  RPdfPrintResult Rpdf_print_get_last_result(void); /* of the last Rpdf_print, _print_file, _document_print or _view_print */
  ```
  `Rpdf_print`'s return is unchanged (callers testing `!Rpdf_print(...)` keep working); a failure's detail stays in `Rerror_get_last`. A C test covers the paths that run headless: `dialog` off writing to `output`, and a failure (bytes that aren't a PDF).
- **macOS splits the print panel from the operation**: the panel runs with `runModalWithPrintInfo:` (OK or Cancel), then `runOperation` with the panel off; the preview and "Save as PDF" still come from the panel. A `NO` from the operation after an OK is a failure.
- **`printPdf` and `PdfViewState.print` return a `PrintResult`** instead of a `Boolean`:
  ```kotlin
  sealed interface PrintResult {
      data object Sent : PrintResult                       // handed to the print system
      data object Cancelled : PrintResult
      data class Failed(val message: String) : PrintResult // Raven's error detail
  }
  ```
  `PdfViewState.print` with nothing loaded is `Failed("no document")`. A breaking change to compose-raven's own API, while nothing is released. Compose has no print API; Android's `PrintJob` states are the nearest precedent, and this one stops at "sent".
- **Batch 17 is proved by the samples it already touches**, with headless tests, and no new sample or test app: `samples/plot` (Plot extras), `samples/pdf` (search, links, outline and labels, and printing's result), `samples/web-view` (web view extras) and `samples/studio` (NodeGraph's view). `samples/pdf` shows the result under its toolbar: "Sent to the printer", "Printing cancelled" or "Couldn't print: …".
