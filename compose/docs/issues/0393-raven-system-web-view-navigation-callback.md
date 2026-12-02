---
status: open
---

# Raven: system web view navigation callback

Let the application accept or refuse the navigations a page starts. Spec: [11: change 35](../spec.md#11-required-raven-changes). Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: system web view calls with replies](archive/0391-raven-system-web-view-calls-with-replies.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `typedef int (*RSystemWebViewNavigationCallback)(Rid view, const char* url, int new_window, void* user_data)` and `Rsystem_web_view_set_navigation_callback`, in `raven_controls.h`: called synchronously on the UI thread for main-frame navigations the page starts (link clicks, redirects, `location =`), not the application's `load*` calls; `R_FALSE` cancels (WKWebView's `decidePolicyForNavigationAction`, WebView2's `NavigationStarting`).
- [ ] `new_window` set for `target="_blank"` and `window.open`, which still load in the same view when allowed, without asking again.
- [ ] A C test on the unsupported path, and with an engine: a link allowed, one refused, a new window flagged.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 35 marked made.
