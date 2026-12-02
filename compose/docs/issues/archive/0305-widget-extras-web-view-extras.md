---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: paul
---

# Widget extras: web view extras

## Question

Which web view extras to design over [The web: WebView and WebViewState](archive/0269-the-web-webview-and-webviewstate.md): calls from the page that wait for a reply (a layer over `evaluateJavaScript`, no C change); intercepting a navigation (a Raven change crossing into Kotlin on the UI thread); menus and popups over the view (hiding it while one is open, or Raven compositing); the native view's handle from common Kotlin. From [compose-raven phase 5 widgets](maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified), raised by [The web: SystemWebView](archive/0249-the-web-systemwebview.md).

## Resolution

Resolved on 2026-12-01, with the user, in two rounds. All four extras are in, over three fork changes in Raven's SystemWebView. The spec's "not bound: navigation interception, replies to the page, the native view's handle" and "menus, popups and tooltips that cross it go under it" change accordingly; the back key stays unbound.

- **Fork change: calls from the page that wait for a reply.** Raven's injected script (both platforms) gains `window.raven.call(name, value)`, returning a Promise, beside `postMessage`.
  ```c
  typedef void (*RSystemWebViewCallCallback)(Rid view, uint64_t id, const char* name, const char* value, void* user_data);
  void Rsystem_web_view_set_call_callback(Rid view, RSystemWebViewCallCallback callback, void* user_data);
  void Rsystem_web_view_reply(Rid view, uint64_t id, const char* result, const char* error); /* error non-NULL rejects */
  ```
  `value` is passed as `postMessage` passes one (a string as it is, anything else as JSON); `result` reaches the page as a string. Raven rejects a call itself when there is no callback, and when the page navigates before the reply (a late reply finds nothing). Calls never reach the message callback. Owning it in C, not as a Kotlin envelope over `postMessage`, gives every binding the calls and lets a C test cover them.
- **`rememberWebViewBridge { on("name") { value: String -> "reply" } }`**, passed as `WebView(…, bridge)`; plain `onMessage` stays. Handlers suspend and run in the `WebView`'s composition scope, cancelled (the call rejected) when the view leaves. A throw rejects with its message, and an unknown name with "no handler for name". Strings both ways, no serialization layer: the page stringifies and parses. The latest handlers after a recomposition are used.
- **Fork change: intercepting a navigation.**
  ```c
  typedef int (*RSystemWebViewNavigationCallback)(Rid view, const char* url, int new_window, void* user_data);
  void Rsystem_web_view_set_navigation_callback(Rid view, RSystemWebViewNavigationCallback callback, void* user_data);
  ```
  Called synchronously on the UI thread for main-frame navigations the page starts (link clicks, redirects, `location =`), not for the app's own `load*` calls; `R_FALSE` cancels (WKWebView's `decidePolicyForNavigationAction`, WebView2's `NavigationStarting`). `new_window` marks `target="_blank"` and `window.open`, which Raven already loads in the same view on both platforms; allowing one loads it there, without asking again.
- **`WebView(…, onNavigate: (WebNavigation) -> Boolean = { true })`**, `WebNavigation(url, isNewWindow)`: compose-webview-multiplatform's `RequestInterceptor` cut down to allow or reject. A "modify" is a reject and then `loadUrl`; an app sends external links to `LocalUriHandler`.
- **Fork change: Raven's drawing over a web view.** Everything Raven paints over the widget tree (popup layers, menus, tooltips, the drag label, the island) is cut out of a web view it overlaps, as bounding rectangles, so it shows through. `rvn_system_web_view_native_sync` updates the cut-outs each frame, only while something overlaps: a window region on the view's host window on Windows, a mask layer on the `WKWebView` on macOS. Rounded corners and shadows show as square cut-outs. Native viewports have the same problem and go to the map's fog.
- **`WebViewState.nativeHandle: COpaquePointer?`**: the `WKWebView*` or the `ICoreWebView2Controller*` (`Rsystem_web_view_get_native_handle`), null where there is no engine or no view. Documented, untested beyond null, used through platform interop; an escape hatch that takes pressure off further extras.
- **Proof**: `samples/web-view` gains a page button awaiting `raven.call("pickColor")`, answered from Raven's color picker; external links refused by `onNavigate` and opened with `LocalUriHandler`; and a `DropdownMenu` crossing the page. Headless tests send Raven's call and navigation callbacks as its callbacks: a reply, a throw, an unknown name, cancellation, a navigation allowed and refused, and `nativeHandle` null without an engine. C tests cover the call and navigation APIs on the unsupported path. Batch 17's sample or test app is still chosen in [Widget extras: printing's result](../0307-widget-extras-printings-result.md).
