---
status: closed
---

# Raven: system web view calls with replies

Let a page call the application and await its reply. A SystemWebView's page can only post one-way messages today. Spec: [11: change 34](../spec.md#11-required-raven-changes). Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [PdfView: links, outline, page labels and metadata](archive/0390-pdfview-links-outline-page-labels-and-metadata.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Raven's injected script (WKWebView and WebView2) gains `window.raven.call(name, value)`, returning a Promise; the call never reaches the message callback.
- [x] `typedef void (*RSystemWebViewCallCallback)(Rid view, uint64_t id, const char* name, const char* value, void* user_data)`, `Rsystem_web_view_set_call_callback` and `Rsystem_web_view_reply(view, id, result, error)` (an error rejects), in `raven_controls.h`: `value` passed as `postMessage` passes one, `result` reaching the page as a string.
- [x] Raven rejects a call itself without a callback, and when the page navigates before the reply; a late reply finds nothing.
- [x] A C test of the calls on the unsupported path, and on macOS and Windows where `tests/test_cocoa_web_view.m` and `tests/test_win32_web_view.c` run an engine: a call answered, one rejected, one dropped by a navigation.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 34 marked made.

## Resolution

Built on 2026-12-02, in commit `6725af8`.

- **The bridge script** (WKWebView's in `webkit_web_view.m` and WebView2's in `win32_web_view.c`, the same script) gains `window.raven.call(name, value)`: a promise kept by the page under its own id, the call posted as `"\1raven-call:<id>:<name, percent-encoded>:<value>"`, and a non-writable `window.__ravenReply(id, ok, value)` settling it.
- **The widget** (`system_web_view.c`) keeps those messages from the message callback, gives `RSystemWebViewCallCallback` (`Rsystem_web_view_set_call_callback`) an id of Raven's (global, so a later page's ids never meet an old answer), the decoded name and the value; `Rsystem_web_view_reply(view, id, result, error)` settles it with a script through `Rsystem_web_view_run_javascript`, the text a JavaScript string literal. Without a callback a call is rejected at once; a navigation (`RVN_PWEB_LOADING`, or the address changing) rejects the pending calls in the page, which may still hear it, and forgets them, so a late reply finds nothing.
- **Tests**: `test_calls` in `tests/test_cocoa_web_view.m` over a real WKWebView (a call without a callback rejected, one answered with its value as JSON, one rejected with an odd name carried whole, one dropped by a navigation, a late and an unknown reply settling nothing); `tests/test_system_web_view.c` checks the calls are safe without an engine. All 108 C tests pass; bindings regenerated; compose-raven builds and passes.

**Not run**: WebView2 (`test_win32_web_view.c` runs only on Windows); its script changed with WKWebView's. **Reference**: `docs/reference.html` documents none of the system web view's functions (upstream's gap), so these stay out of it too. Spec section 11's change 34 marked made. Upstream proposal: [Propose system web view calls with replies upstream](../on-hold/0392-propose-system-web-view-calls-with-replies-upstream.md), on hold.
