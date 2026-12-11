---
status: open
---

# Animation: animateContentSize

Build `Modifier.animateContentSize` as a size layer that follows its content's desired size through an animation, as [Animation](../spec.md#animation-compose-parity) designs it. The yardstick finds it in 1.4% of files. No Raven change. Built after [Layout: size layers](archive/0457-layout-size-layers.md), whose layers it uses. From [Compose parity: animation](archive/0437-compose-parity-animation.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.animateContentSize(animationSpec = spring(…), finishedListener)` in Compose's package: a size layer at its place in the chain whose size animates to its content's desired size when that changes, clipping while it moves, and with no animation on the first layout.
- [ ] Tests: text growing and shrinking, an interruption turning round from where it is, padding before it outside the animation and after it inside, `finishedListener` called with the initial and target sizes.
- [ ] Spec section 12: `animateContentSize` out of the missing-animations row.
- [ ] Proved by the yardstick: out of the gaps, and how the corpora use it (a corpus file with an expanding card, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
