---
status: open
---

# Raven: a print's result

Tell a cancelled print from a failed one. `Rpdf_print` and its siblings say `R_FALSE` for both. Spec: [11: change 38](../spec.md#11-required-raven-changes). Planned in [Widget extras: printing's result](archive/0307-widget-extras-printings-result.md).

**Depends on:** [NodeGraph: view observed](archive/0400-nodegraph-view-observed.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `RPdfPrintResult` (`R_PDF_PRINT_SENT = 0x05E0`, `_CANCELLED`, `_FAILED`) and `Rpdf_print_get_last_result(void)`, of the last `Rpdf_print`, `_print_file`, `_document_print` or `_view_print`, in `raven_controls.h`; the functions' returns unchanged, a failure's detail in `Rerror_get_last`.
- [ ] Windows: a false `PrintDlgW` with `CommDlgExtendedError() == 0` cancelled. Linux: Raven's printer dialog cancelled, `lp`/`lpr`'s exit status a failure. macOS: the print panel run with `runModalWithPrintInfo:`, then `runOperation` with the panel off, so a Cancel is known and a `NO` after an OK is a failure.
- [ ] A C test of the headless paths: `R_PDF_PRINT_NO_DIALOG` writing to `output` (sent) and bytes that aren't a PDF (failed); the macOS panel's Cancel checked by hand.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 38 marked made.
