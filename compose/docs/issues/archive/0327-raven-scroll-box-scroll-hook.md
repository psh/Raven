---
status: closed
---

# Raven: scroll box scroll hook

Offer each scroll of the user to a callback before and after the scroll box applies it, so compose-raven can run Compose's nested scroll chain. Spec: [11: change 21](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Drag and drop: TreeView and TileView](archive/0326-drag-and-drop-treeview-and-tileview.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rscroll_box_set_scroll_hook(Rid box, RScrollHook hook, void* user_data)` and `typedef void (*RScrollHook)(Rid box, RScrollHookPhase phase, RScrollSource source, float available_x, float available_y, float* consumed_x, float* consumed_y, void* user_data)` in `raven_layout.h`: `R_SCROLL_HOOK_PRE` before the box applies a delta (what the hook consumes is taken off it), `R_SCROLL_HOOK_POST` after it (with what was left); sources `R_SCROLL_SOURCE_WHEEL`, `_TOUCH` and `_GLIDE`. Scrollbar drags, keys and `Rscroll_box_set_offset` are not offered.
- [x] The box's whole-event wheel chaining (a box at the end of its range lets the wheel bubble up) unchanged.
- [x] A C test: a hook taking part of a wheel step before the box, what is left after it at the end of the range, a touch drag and a glide's steps reported, a scrollbar drag not reported.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 21 marked made.

## Resolution

Built on 2026-12-01, in commit `74685b5`.

- **`raven_layout.h`** gains `RScrollHookPhase` (`R_SCROLL_HOOK_PRE = 0x0C60`, `_POST`), `RScrollSource` (`R_SCROLL_SOURCE_WHEEL = 0x0C70`, `_TOUCH`, `_GLIDE`), `RScrollHook` and `Rscroll_box_set_scroll_hook`. `available` is a change of the box's offset, positive towards the end; what the hook writes into `consumed` is kept on the same side of 0 and within what is available.
- **`scroll_box.c`**: the wheel and the pan (a finger, or the glide when coasting) go through one function: the hook before, the rest applied to the bars, the hook after with what is left (all that lay past the end once a bar got there; nothing otherwise, as a fraction of a unit is kept for the next step). The wheel's return, and so its chaining to the box above, is "the box moved or the hook took some": unchanged without a hook. A hook that destroys the box ends the scroll.
- **`test_scroll_hook`** in `tests/test_touch.c`: a wheel step of 48 shared 20/28, one wholly taken (the box stays), 48 left at the end of the range, a finger's drag and its glide offered with their sources, and a scrollbar drag not offered. All 108 C tests pass.
- **Bindings** regenerated (21 files), `bindgen.py --check` passing; **`docs/reference.html`** gains the two enums, the callback, the function and its index link.
- **Spec** section 11's change 21 marked made; `api-coverage.md` refreshed (1,732 declared). The upstream proposal is [Propose scroll box scroll hook upstream](../on-hold/0328-propose-scroll-box-scroll-hook-upstream.md), on hold, with its commit noted.
