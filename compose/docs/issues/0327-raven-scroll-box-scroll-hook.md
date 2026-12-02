---
status: open
---

# Raven: scroll box scroll hook

Offer each scroll of the user to a callback before and after the scroll box applies it, so compose-raven can run Compose's nested scroll chain. Spec: [11: change 21](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Drag and drop: TreeView and TileView](archive/0326-drag-and-drop-treeview-and-tileview.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Rscroll_box_set_scroll_hook(Rid box, RScrollHook hook, void* user_data)` and `typedef void (*RScrollHook)(Rid box, RScrollHookPhase phase, RScrollSource source, float available_x, float available_y, float* consumed_x, float* consumed_y, void* user_data)` in `raven_layout.h`: `R_SCROLL_HOOK_PRE` before the box applies a delta (what the hook consumes is taken off it), `R_SCROLL_HOOK_POST` after it (with what was left); sources `R_SCROLL_SOURCE_WHEEL`, `_TOUCH` and `_GLIDE`. Scrollbar drags, keys and `Rscroll_box_set_offset` are not offered.
- [ ] The box's whole-event wheel chaining (a box at the end of its range lets the wheel bubble up) unchanged.
- [ ] A C test: a hook taking part of a wheel step before the box, what is left after it at the end of the range, a touch drag and a glide's steps reported, a scrollbar drag not reported.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 21 marked made.
