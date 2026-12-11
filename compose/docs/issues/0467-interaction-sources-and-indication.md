---
status: open
---

# Interaction: sources and indication

Build interaction sources and the default indication as [Interaction and semantics](../spec.md#interaction-and-semantics-compose-parity) designs them: `MutableInteractionSource` fed from Raven's hover, press and focus events, `collectIs*AsState`, and `clickable`'s default indication drawn in a decoration. The yardstick finds `MutableInteractionSource` in 4.0% of files, the area's largest gap, and `clickable`'s `role`/`indication`/`interactionSource` in 3.0%. No Raven change. Built after [Modifiers that draw: decorations](archive/0448-modifiers-that-draw-decorations.md), whose decorations the indication draws in. From [Compose parity: interaction and semantics](archive/0441-compose-parity-interaction-and-semantics.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Interaction`, `InteractionSource`, `MutableInteractionSource` (`interactions`, `emit`, `tryEmit`), `HoverInteraction`, `PressInteraction`, `FocusInteraction`, `DragInteraction`, and `collectIsHoveredAsState`, `collectIsPressedAsState`, `collectIsFocusedAsState`, in Compose's packages.
- [ ] `interactionSource` on `clickable`, `combinedClickable`, `hoverable` (new), `focusable`, `draggable`, `Button`, `OutlinedButton`, `TextButton`, `Checkbox`, `RadioButton`, `Switch`, `Slider` and `TextField`, emitting from the widget's events; a press cancelled when the pointer leaves or a drag takes it; one source shared by two composables. Tests for each interaction, driven by the test API's pointer and keys.
- [ ] `Indication`, `LocalIndication` and compose-raven's default: Raven's `rowHovered` and `controlPressed` shades over the composable in a decoration while hovered or pressed; `indication = null` none. `clickable(interactionSource, indication, role, onClickLabel)` and `combinedClickable`'s same, `role` the accessible role, the labels ignored.
- [ ] Every sample checked by eye for clickables that now show hover and press, and any that shouldn't given `indication = null`.
- [ ] Spec section 12: `draggable`'s row loses "no `interactionSource`"; the hovered/pressed colours row says they are an extra beside interactions; rows in for the click labels ignored, a custom `Indication`/`IndicationNodeFactory`, and `PointerEventPass` ignored.
- [ ] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, these out of the gaps, and how the corpora use it (a corpus file collecting hover from a `MutableInteractionSource`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
