---
status: open
---

# Raven: drawing over a system web view

Show Raven's popups, menus and tooltips over a SystemWebView: today they go under the native view. Spec: [11: change 36](../spec.md#11-required-raven-changes). Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: system web view navigation callback](archive/0393-raven-system-web-view-navigation-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Everything Raven paints over the widget tree (popup layers, menus, tooltips, the drag label, the island) cut out of a web view it overlaps, as bounding rectangles: `rvn_system_web_view_native_sync` updates the cut-outs each frame, only while something overlaps.
- [ ] Windows: a window region on the view's host window; macOS: a mask layer on the `WKWebView`.
- [ ] The header's note that Raven can't draw over the view updated.
- [ ] A C test of the rectangles computed (a popup over the view, one beside it, one partly over), on the unsupported path through the platform's recorded rectangles; checked by hand on macOS and Windows.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 36 marked made.
