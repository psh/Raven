---
status: closed
---

# Raven: scroll box drawn offset and animated offset

Report where a scroll box's content is drawn while it glides, and let the application glide it, so `ScrollState.value` follows what is drawn and `animateScrollTo` glides. Spec: [11: change 22](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Raven: scroll box scroll hook](archive/0327-raven-scroll-box-scroll-hook.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rscroll_box_get_drawn_offset(Rid box, float* x, float* y)`: the offset drawn this frame, which reaches `Rscroll_box_get_offset` (the target) when the glide settles.
- [x] `Rscroll_box_animate_offset(Rid box, float x, float y)`: sets the target and glides to it with the box's spring, as the wheel does; `Rscroll_box_set_offset` still jumps.
- [x] A C test: a wheel step and an animated offset, the drawn offset moving between the old and new targets frame by frame and settling on the target.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 22 marked made.

## Resolution

Built on 2026-12-01, in commit `eb35807`, with one correction to the plan.

- **`Rscroll_box_get_drawn_offset(box, x, y)`**: the value of each bar's `shown` spring (the offset once the spring hasn't started): between where it was and `Rscroll_box_get_offset`, the target, which it reaches when the glide settles.
- **`Rscroll_box_animate_offset(box, x, y)`**: sets the target, and what is drawn glides there with the box's spring, as after the wheel.
- **The correction**: the plan said `Rscroll_box_set_offset` "still jumps", but it already glided, and `test_animation`'s "scrolling toward the start is still smooth" relies on it. Making it jump would have changed upstream behaviour, so it keeps its glide, now documented; `Rscroll_box_animate_offset` is the same scroll under the name a binding's animated scroll asks for. A `scrollTo` that must not glide needed its own call: `Rscroll_box_jump_to_offset`, added in `e7000e3` for [Nested scroll: nestedScroll and the drawn scroll position](0331-nested-scroll-nestedscroll-and-the-drawn-scroll-position.md).
- **`test_drawn_offset`** in `tests/test_touch.c`, with animations on at a 1/60 s step: a wheel step, an animated offset and a set offset, the drawn offset strictly between the old and new targets after a frame, moving on the next, and settling on the target. All 108 C tests pass, `test_animation` included.
- **Bindings** regenerated, `bindgen.py --check` passing; **`docs/reference.html`** gains both functions and documents `set_offset`'s glide and `get_offset` as the target.
- **Spec** section 11's change 22 marked made, with the correction; `api-coverage.md` refreshed (1,734 declared). The upstream proposal is [Propose scroll box drawn offset upstream](../on-hold/0330-propose-scroll-box-drawn-offset-upstream.md), on hold, with its commit noted.
