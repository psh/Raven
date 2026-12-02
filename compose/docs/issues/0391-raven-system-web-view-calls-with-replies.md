---
status: open
---

# Raven: system web view calls with replies

Let a page call the application and await its reply. A SystemWebView's page can only post one-way messages today. Spec: [11: change 34](../spec.md#11-required-raven-changes). Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [PdfView: links, outline, page labels and metadata](archive/0390-pdfview-links-outline-page-labels-and-metadata.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Raven's injected script (WKWebView and WebView2) gains `window.raven.call(name, value)`, returning a Promise; the call never reaches the message callback.
- [ ] `typedef void (*RSystemWebViewCallCallback)(Rid view, uint64_t id, const char* name, const char* value, void* user_data)`, `Rsystem_web_view_set_call_callback` and `Rsystem_web_view_reply(view, id, result, error)` (an error rejects), in `raven_controls.h`: `value` passed as `postMessage` passes one, `result` reaching the page as a string.
- [ ] Raven rejects a call itself without a callback, and when the page navigates before the reply; a late reply finds nothing.
- [ ] A C test of the calls on the unsupported path, and on macOS and Windows where `tests/test_cocoa_web_view.m` and `tests/test_win32_web_view.c` run an engine: a call answered, one rejected, one dropped by a navigation.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 34 marked made.
