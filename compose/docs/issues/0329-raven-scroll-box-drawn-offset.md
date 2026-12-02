---
status: open
---

# Raven: scroll box drawn offset and animated offset

Report where a scroll box's content is drawn while it glides, and let the application glide it, so `ScrollState.value` follows what is drawn and `animateScrollTo` glides. Spec: [11: change 22](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Raven: scroll box scroll hook](archive/0327-raven-scroll-box-scroll-hook.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Rscroll_box_get_drawn_offset(Rid box, float* x, float* y)`: the offset drawn this frame, which reaches `Rscroll_box_get_offset` (the target) when the glide settles.
- [ ] `Rscroll_box_animate_offset(Rid box, float x, float y)`: sets the target and glides to it with the box's spring, as the wheel does; `Rscroll_box_set_offset` still jumps.
- [ ] A C test: a wheel step and an animated offset, the drawn offset moving between the old and new targets frame by frame and settling on the target.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 22 marked made.
