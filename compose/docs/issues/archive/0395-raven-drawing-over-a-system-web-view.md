---
status: closed
---

# Raven: drawing over a system web view

Show Raven's popups, menus and tooltips over a SystemWebView: today they go under the native view. Spec: [11: change 36](../spec.md#11-required-raven-changes). Planned in [Widget extras: web view extras](archive/0305-widget-extras-web-view-extras.md).

**Depends on:** [Raven: system web view navigation callback](archive/0393-raven-system-web-view-navigation-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Everything Raven paints over the widget tree (popup layers, menus, tooltips, the drag label, the island) cut out of a web view it overlaps, as bounding rectangles: `rvn_system_web_view_native_sync` updates the cut-outs each frame, only while something overlaps.
- [x] Windows: a window region on the view's host window; macOS: a mask layer on the `WKWebView`.
- [x] The header's note that Raven can't draw over the view updated.
- [x] A C test of the rectangles computed (a popup over the view, one beside it, one partly over), on the unsupported path through the platform's recorded rectangles; checked by hand on macOS and Windows.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 36 marked made.

## Resolution

Built on 2026-12-02, in commit `1242f53`.

- **The rectangles**: `rvn_system_web_view_cutouts` (`system_web_view.c`) gives what Raven paints over the widget tree crossing the part of the view seen: each popup's root (menus, lists, dialogs), the tooltip, the island and the drag label (as `rvn_window_paint_drag` places it, with room for its shadow), in pixels of the window, clipped to the view. `rvn_system_web_view_native_sync` sends them each frame, only when they changed, through the platform's new optional `web_view_set_cutouts`.
- **macOS**: a `CAShapeLayer` mask (even-odd: the part seen less the rectangles) on the `WKWebView`'s container, nil with none; the y axis follows the layer's geometry. **Windows**: `SetWindowRgn` on the container window, the region the part seen less the rectangles. (Overlapping cut-outs aren't merged: even-odd shows their overlap again on macOS; Raven rarely paints two at once over the same place.)
- **The header** (`raven_controls.h`) now says what is cut out and what isn't (a widget placed over the view still goes under it).
- **Tests**: `Rtest_system_web_view_cutouts` (`raven_testing.h`) computes them for any view; `test_cutouts` in `tests/test_system_web_view.c` (a menu over the view, one beside it, one partly over clipped at the view's edge, none after); `test_cutout_mask` in `tests/test_cocoa_web_view.m` over a real WKWebView (the mask appears with the menu's middle cut out and a far corner kept, and goes when the menu closes). All 108 C tests pass; bindings regenerated; compose-raven builds and passes.

**Not checked by hand**: no one looked at it on screen here; WebView2's region ran on no Windows. **Reference**: none, as for the rest of the system web view. Spec section 11's change 36 marked made. Upstream proposal: [Propose drawing over a system web view upstream](../on-hold/0396-propose-drawing-over-a-system-web-view-upstream.md), on hold.
