---
status: closed
---

# samples/web-view

Port Raven's `examples/web_view`. Spec: [10: samples/web-view](../../spec.md#samplesweb-view-phase-5). Planned in [The web: SystemWebView](0249-the-web-systemwebview.md).

**Depends on:** [The web: WebView and WebViewState](0269-the-web-webview-and-webviewstate.md).

## Deliverables

- [x] `samples/web-view`: Back, Forward, Reload, Home, the address field, the title and status, the colour picker setting the page's CSS variable, "Ask the page for its size", the message log; `welcome.html` read from Raven's example.
- [x] A headless test checking the controls on the unsupported path.
- [x] No port gaps; the roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28.

- **`samples/web-view`** (`WebViewSample()`, `launch-web-view`):
  - The build writes the path of Raven's `examples/web_view` into `EXAMPLE_DIR`. The sample starts
    on its `pages/welcome.html`, which Home loads again.
  - The toolbar: Back and Forward, enabled from the state; Reload; Home; and the address field,
    loading on Enter (an address without a scheme is a web site). It follows the page only when
    the page's address changes, as the C example's does.
  - The panel: the title; the status ("Loading...", "Loaded", the error, or that the system has no
    engine); the compact colour picker setting the page's `--accent` through
    `evaluateJavaScript`; "Ask the page for its size" with the answer or the failure; and a
    Markdown log of the page's messages, numbered, as the C example writes them.
- **`WebViewSampleTest`** (5), on the unsupported path headless:
  - the status, the welcome page's address in the bar, Back and Forward disabled, the empty log;
  - an address without a scheme and `about:blank` loaded on Enter, then Reload and Home;
  - "Ask the page for its size" logging Raven's failure;
  - two of the page's messages logged in turn, sent as Raven's callback;
  - the address and colour helpers.
- **Not tested**: the tint. Its colour picker is compact, as the C example's is, and the harness's
  `performColorChange` needs the picker's code field; headless there is no page to tint anyway.
  Nor is the real engine: on this Mac the sample shows the page in WebKit, but no test runs it
  there.
- **No port gaps.** The README lists the sample and its launcher, and the roadmap's table marks
  `web_view` built, with batch seven. `api-coverage.md`'s SystemWebView row names the sample; its
  numbers don't change.
