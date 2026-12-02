---
status: closed
---

# WebView: bridge, onNavigate and nativeHandle

Bind changes 34 to 36: calls from the page with replies, intercepted navigations, and the native handle. Spec: [8: WebView](../spec.md#webview-phase-5), section 10's [samples/web-view](../spec.md#samplesweb-view-phase-5) and section 12. Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: drawing over a system web view](archive/0395-raven-drawing-over-a-system-web-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `rememberWebViewBridge { on("name") { value: String -> "reply" } }`, passed as `WebView(…, bridge)`: suspend handlers run in the `WebView`'s composition scope (cancelled, the call rejected, when the view leaves), a throw rejecting with its message, an unknown name with "no handler for name", the latest handlers used. Strings both ways.
- [x] `WebView(…, onNavigate: (WebNavigation) -> Boolean = { true })`, `WebNavigation(url, isNewWindow)`.
- [x] `WebViewState.nativeHandle: COpaquePointer?` (`Rsystem_web_view_get_native_handle`), null without an engine or a view.
- [x] `samples/web-view`: a page button awaiting `raven.call("pickColor")`, answered from Raven's color picker; external links refused by `onNavigate` and opened with `LocalUriHandler`; a `DropdownMenu` crossing the page (change 36).
- [x] Headless tests sending Raven's call and navigation callbacks as its callbacks: a reply, a throw, an unknown name, cancellation, a navigation allowed and refused; `nativeHandle` null without an engine.
- [x] The spec's sections checked against what was built, and `api-coverage.md`'s SystemWebView row (the native handle now bound).

## Resolution

Built on 2026-12-02.

- **`rememberWebViewBridge { on("name") { value -> "reply" } }`** (`WebViewBridgeScope`, `WebViewBridge`), passed as `WebView(…, bridge)`: a call (`WebViewCall`, over `Rsystem_web_view_set_call_callback`) runs its handler in the `WebView`'s composition scope; its result resolves the page's promise, a throw rejects it with its message, an unknown name with "no handler for name", and the view leaving cancels it (rejected with "cancelled" while the view is still there). The latest handlers are used. Replies go through `webCalls` (`Rsystem_web_view_reply`), a seam for the tests.
- **`WebView(…, onNavigate: (WebNavigation) -> Boolean = { true })`**, `WebNavigation(url, isNewWindow)` (`WebViewNavigation`, over the navigation callback). `onMessage` stays the last parameter, for the trailing lambda the samples use.
- **`WebViewState.nativeHandle: COpaquePointer?`** (`Rsystem_web_view_get_native_handle`), null without an engine or a view.
- **`samples/web-view`**: a More `DropdownMenu` crossing the page (cut out of it, change 36) with the bridge page, Home and Reload; a bridge page of the sample's own whose button awaits `raven.call("pickColor")`, answered with the colour of Raven's picker; links to the web refused by `onNavigate` and opened through `LocalUriHandler`.
- **Tests**: `WebViewBridgeTest` (3): replies, the latest handler, a throw, an unknown name; a call cancelled when the view leaves; a navigation allowed and one refused, `nativeHandle` null without an engine. `WebViewSampleTest` gains the menu loading the bridge page and its pages allowed. `WebViewTest` passes unchanged. Every module's `macosArm64Test` passes; `api-coverage.md`'s SystemWebView row and numbers updated. The page side was tested in Raven's own engine test (0391, 0393) over WKWebView.
