---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: paul
---

# Compose parity: interaction and semantics

## Question

How compose-raven offers Compose's interaction state and semantics: `MutableInteractionSource` and `collectIsHoveredAsState` (and pressed, focused), `clickable(role, indication, interactionSource, onClickLabel)`, `LocalIndication`, `selectable`, `toggleable` and `selectableGroup`, `focusProperties`, and the semantics `liveRegion`, `stateDescription`, `clearAndSetSemantics` and `mergeDescendants` (13% of files; a third of KotlinConf's). Whether Raven's widgets can report hover, press and focus as interactions (section 12 has explicit hovered and pressed colours instead), and what Raven's accessibility tree takes. After the modifiers that draw, whose design an indication follows. From [Compose parity](../maps/0431-compose-parity.md), proposed by [Compose parity: a yardstick](0432-compose-parity-a-yardstick.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 7, Interaction and semantics](../../spec.md#interaction-and-semantics-compose-parity)
with [section 11, change 43](../../spec.md#11-required-raven-changes), and filed as
[Raven: moving focus](../0465-raven-moving-focus.md) (its upstream proposal
[on hold](../on-hold/0466-propose-moving-focus-upstream.md)),
[Interaction: sources and indication](../0467-interaction-sources-and-indication.md),
[Interaction: selectable, toggleable and semantics](../0468-interaction-selectable-toggleable-and-semantics.md)
and [Focus: moveFocus and focusProperties](../0469-focus-movefocus-and-focusproperties.md);
[Text fields: KeyboardOptions and IME actions](../0464-text-fields-keyboardoptions-and-ime-actions.md)
now waits on the last.

- **Interaction sources** fed from Raven's hover, press and focus events, on the modifiers and
  Raven's own controls; no Raven change; the explicit hovered and pressed colours stay an extra.
- **A default indication**: Raven's hover and pressed shades in a decoration, so a clickable shows
  feedback as Compose's does (a visible change to existing apps, accepted); `null` for none; no
  custom `Indication`.
- **`clickable(role)`** the accessible role; the click labels ignored (Raven's press action has none).
- **`selectable`, `toggleable`, `selectableGroup`** composed from clickable, Raven's checked state,
  roles and group; `selected` is checked. No Raven change.
- **Semantics** in compose-raven: a live region announces its changes, `stateDescription` is the
  description, clearing and merging name the widget and hide its descendants.
- **Moving focus**: a small Raven change (change 43), for `moveFocus(Next | Previous)` and the IME
  actions' default; graduated `FocusManager.moveFocus` from the fog. `focusProperties { canFocus }`.
- **Ruled out**, each a section 12 row: other focus directions and `focusProperties`' links, custom
  `Indication`s, `InputMode`, and `PointerEventPass` (ignored). `onPreviewKeyEvent` stays in the fog.
