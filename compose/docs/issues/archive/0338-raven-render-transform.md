---
status: closed
---

# Raven: render transform

Let the application move and scale what a widget draws, so compose-raven can run Compose's enter and exit transitions and `graphicsLayer` itself. Spec: [11: change 25](../spec.md#11-required-raven-changes). Planned in [Popups and motion: exit transitions](archive/0292-popups-and-motion-exit-transitions.md).

**Depends on:** [Popups: Popup](archive/0337-popups-popup.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rwidget_set_render_transform(Rid widget, float translate_x, float translate_y, float scale_x, float scale_y, float origin_x, float origin_y)` in `raven_widget.h`: what the widget and its children draw, translated and scaled about the origin (in the widget's units); layout and hit-testing untouched, as a transition's are. The identity (0, 0, 1, 1) is the default, and it combines with a transition playing.
- [x] A C test: a translated and a scaled widget drawn where expected (a golden on the null backend's capture, or the painter's recorded commands), its layout and hit area unchanged.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 25 marked made.

## Resolution

Built on 2026-12-02, in commit `098c81c`: `Rwidget_set_render_transform(widget, tx, ty, sx, sy, ox, oy)` in `raven_widget.h`, kept on the widget and applied in `paint.c` around the class's transform and a playing transition (each is v -> v * s + c; the composition is expressed again about the same pivot for `rvn_drawlist_transform`, and the IME rectangle follows it). Layout and hit-testing are untouched. `test_render_transform` in `tests/test_render.c` checks pixels on Vulkan and Metal: moved, doubled about its top-left, halved about its centre, back to the identity, with its layout and hit area unchanged. All 108 C tests pass; bindings regenerated; the reference gains the entry. Spec section 11's change 25 marked made; `api-coverage.md` refreshed (1,738 declared). Upstream proposal: [Propose render transform upstream](../on-hold/0339-propose-render-transform-upstream.md), on hold.
