---
status: open
---

# WebView: bridge, onNavigate and nativeHandle

Bind changes 34 to 36: calls from the page with replies, intercepted navigations, and the native handle. Spec: [8: WebView](../spec.md#webview-phase-5), section 10's [samples/web-view](../spec.md#samplesweb-view-phase-5) and section 12. Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: drawing over a system web view](archive/0395-raven-drawing-over-a-system-web-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `rememberWebViewBridge { on("name") { value: String -> "reply" } }`, passed as `WebView(…, bridge)`: suspend handlers run in the `WebView`'s composition scope (cancelled, the call rejected, when the view leaves), a throw rejecting with its message, an unknown name with "no handler for name", the latest handlers used. Strings both ways.
- [ ] `WebView(…, onNavigate: (WebNavigation) -> Boolean = { true })`, `WebNavigation(url, isNewWindow)`.
- [ ] `WebViewState.nativeHandle: COpaquePointer?` (`Rsystem_web_view_get_native_handle`), null without an engine or a view.
- [ ] `samples/web-view`: a page button awaiting `raven.call("pickColor")`, answered from Raven's color picker; external links refused by `onNavigate` and opened with `LocalUriHandler`; a `DropdownMenu` crossing the page (change 36).
- [ ] Headless tests sending Raven's call and navigation callbacks as its callbacks: a reply, a throw, an unknown name, cancellation, a navigation allowed and refused; `nativeHandle` null without an engine.
- [ ] The spec's sections checked against what was built, and `api-coverage.md`'s SystemWebView row (the native handle now bound).
