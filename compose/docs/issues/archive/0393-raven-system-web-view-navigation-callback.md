---
status: closed
---

# Raven: system web view navigation callback

Let the application accept or refuse the navigations a page starts. Spec: [11: change 35](../spec.md#11-required-raven-changes). Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: system web view calls with replies](archive/0391-raven-system-web-view-calls-with-replies.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `typedef int (*RSystemWebViewNavigationCallback)(Rid view, const char* url, int new_window, void* user_data)` and `Rsystem_web_view_set_navigation_callback`, in `raven_controls.h`: called synchronously on the UI thread for main-frame navigations the page starts (link clicks, redirects, `location =`), not the application's `load*` calls; `R_FALSE` cancels (WKWebView's `decidePolicyForNavigationAction`, WebView2's `NavigationStarting`).
- [x] `new_window` set for `target="_blank"` and `window.open`, which still load in the same view when allowed, without asking again.
- [x] A C test on the unsupported path, and with an engine: a link allowed, one refused, a new window flagged.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 35 marked made.

## Resolution

Built on 2026-12-02, in commit `677797b`.

- **`RSystemWebViewNavigationCallback`** and **`Rsystem_web_view_set_navigation_callback`** in `raven_controls.h`; the core's `rvn_web_view_decide(user, url, new_window)` (`platform.h`, `system_web_view.c`) calls it synchronously, R_TRUE without one.
- **WKWebView** (`webkit_web_view.m`): `decidePolicyForNavigationAction` asks for main-frame navigations; a navigation with no target frame is left to `createWebViewWithConfiguration`, which asks once with `new_window` and, when allowed, loads in this view without asking again. The core's own loads (load_url, file loads, load_html, back, forward, reload) mark the next navigation as its own, cleared when it starts.
- **WebView2** (`win32_web_view.c`): `NavigationStarting` asks and cancels (`put_Cancel`; the arguments' declaration in `webview2_com.h` extended to reach it); `NewWindowRequested` asks with `new_window`; the same marking of the core's own navigations.
- **Tests**: `test_navigation_callback` in `tests/test_cocoa_web_view.m` over a real WKWebView (the app's load not asked about, a link refused and the page staying, one allowed, a `target="_blank"` link flagged, asked once and loading here); `tests/test_system_web_view.c` sets and clears the callback without an engine. All 108 C tests pass; bindings regenerated; compose-raven builds and passes.

**Not run**: WebView2 (Windows only). **Reference**: none, as for the rest of the system web view. Spec section 11's change 35 marked made. Upstream proposal: [Propose the system web view navigation callback upstream](../on-hold/0394-propose-system-web-view-navigation-callback-upstream.md), on hold.
