---
status: closed
---

# The web: WebView and WebViewState

Bind Raven's SystemWebView as `WebView(state, onMessage)` with one `WebViewState`. Spec:
[8: WebView](../../spec.md#webview-phase-5) and section 12. Planned in [The web: SystemWebView](0249-the-web-systemwebview.md).

**Depends on:** [samples/diff-view](0267-samples-diff-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `WebView(state, modifier, onMessage)` over `Rsystem_web_view_*`, the message callback giving strings as sent and the rest as JSON.
- [x] `WebViewState` with `rememberWebViewState(url)` and `rememberWebViewStateWithHtml(html, baseUrl)`: `url`, `title`, `isLoading`, `error`, `canGoBack`, `canGoForward` re-read on each event; `loadUrl`, `loadHtml`, `loadFile`, `reload`, `stop`, `goBack`, `goForward`.
- [x] `suspend evaluateJavaScript(script): String`, throwing `WebViewScriptException`; a coroutine cancelled before the answer drops it.
- [x] `WebView.isSupported`.
- [x] Headless tests: the unsupported path (the URL kept, a script throwing), each event updating the state, a message delivered.
- [x] The XML translator's `<SystemWebView>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the SystemWebView row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui's `WebBinding.kt`**: `WebViewChanged` and `WebViewMessage`. The callbacks themselves
  (`onWebViewEvent`, `onWebViewMessage`) and `RavenNode.callbackUserData` are internal API, so a
  test can call them as Raven would. Headless, nothing else can: the spec's "Raven's events sent
  as its callbacks".
- **foundation's `WebView.kt`**:
  - `WebViewState(url)`, and `rememberWebViewState` and `rememberWebViewStateWithHtml`. Its six
    observable values are read again on each event and after each load.
  - A load asked for before the view is there waits for it. Where there is no engine, `url` keeps
    the address asked for, or the HTML's base URL, as Raven does.
  - `reload`, `stop`, `goBack` and `goForward` do nothing without a view.
  - `evaluateJavaScript`:
    - It throws `WebViewScriptException` with Raven's error ("the system web view is not
      available"), or "the web view isn't shown" without a view.
    - Raven is given a script number, not a reference. An answer after the coroutine was cancelled
      finds nothing.
    - The scripts of a view that goes throw, as Raven forgets them and would never answer.
  - `WebView.isSupported`, an object beside the composable.
  - A state given to a second view logs an error.
- **`WebViewTest`** (5) checks:
  - no engine headless: the URL kept and changed by `loadUrl`, the commands doing nothing, and the
    HTML's base URL as the address;
  - a page asked for before the view, loaded once the view is there;
  - a script throwing without a view, and with one, Raven's error;
  - a script cancelled before its answer, nothing resumed and nothing left waiting;
  - Raven's navigated and title events re-reading the page, and a message delivered as sent.
- **The XML translator**: `<SystemWebView>` becomes `WebView(state)`:
  - `Url` as `rememberWebViewState(url)`;
  - `Html` with `BaseUrl` as `rememberWebViewStateWithHtml`;
  - `Source` as a remembered `WebViewState` that loads the file. The path is as written, and the
    app resolves it from its own folder, where Raven resolves it from the XML file's.

  A comment says where the page's messages come, and `OnChanged` is noted. `<WebView>` is
  Raven's other web view (`raven_web.h`), so it isn't an alias. Raven's `examples/web_view`
  translates to a `WebView`.
- **`api-coverage.md`**: the SystemWebView row built; 720 of 1,709 functions (42%), 51 of 58 widget
  types. The native handle is left out, as the spec says.
