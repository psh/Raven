---
status: closed
---

# Raven: a print's result

Tell a cancelled print from a failed one. `Rpdf_print` and its siblings say `R_FALSE` for both. Spec: [11: change 38](../spec.md#11-required-raven-changes). Planned in [Widget extras: printing's result](archive/0307-widget-extras-printings-result.md).

**Depends on:** [NodeGraph: view observed](archive/0400-nodegraph-view-observed.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `RPdfPrintResult` (`R_PDF_PRINT_SENT = 0x05E0`, `_CANCELLED`, `_FAILED`) and `Rpdf_print_get_last_result(void)`, of the last `Rpdf_print`, `_print_file`, `_document_print` or `_view_print`, in `raven_controls.h`; the functions' returns unchanged, a failure's detail in `Rerror_get_last`.
- [x] Windows: a false `PrintDlgW` with `CommDlgExtendedError() == 0` cancelled. Linux: Raven's printer dialog cancelled, `lp`/`lpr`'s exit status a failure. macOS: the print panel run with `runModalWithPrintInfo:`, then `runOperation` with the panel off, so a Cancel is known and a `NO` after an OK is a failure.
- [x] A C test of the headless paths: `R_PDF_PRINT_NO_DIALOG` writing to `output` (sent) and bytes that aren't a PDF (failed); the macOS panel's Cancel checked by hand.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 38 marked made.

## Resolution

Built on 2026-12-02, in commit `9487b42`.

- **`RPdfPrintResult`** (`R_PDF_PRINT_SENT = 0x05E0`, `_CANCELLED`, `_FAILED`) and **`Rpdf_print_get_last_result(void)`** in `raven_controls.h`, set by every `Rpdf_print` (and so `_print_file`, `_document_print`, `_view_print`, including their early failures: a file that can't be read, a document that can't be saved, a view showing none). The returns are unchanged; a failure's detail is in `Rerror_get_last`. Before any print: failed.
- **Cancels**: each platform calls `rvn_print_note_cancelled` (`common.h`). Windows: a false `PrintDlgW` with `CommDlgExtendedError() == 0`. Linux: Raven's dialog closed without Print (one that can't be shown is now an error, so failed); `lp`/`lpr`'s exit status was already a failure. macOS: the panel runs with `runModalWithPrintInfo:` on the operation's print info, then `runOperation` with the panel off; a `NO` after OK is a failure with an error.
- **Test**: `test_pdf_document`: bytes that aren't a PDF give failed; `test_print_to_file` (`R_PDF_PRINT_NO_DIALOG` to `output`) gives sent, and now runs on macOS too, where the print system writes a PDF of its own. All 108 C tests pass; bindings regenerated.

**Not checked by hand**: the macOS panel's Cancel and Print (no one at the screen here), the Windows and Linux dialogs (no such machine). **Reference**: it has no section on PDF printing to extend. Spec section 11's change 38 marked made. Upstream proposal: [Propose a print's result upstream](../on-hold/0402-propose-a-prints-result-upstream.md), on hold.
