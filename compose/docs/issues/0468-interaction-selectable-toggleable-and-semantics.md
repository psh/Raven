---
status: open
---

# Interaction: selectable, toggleable and semantics

Build `selectable`, `toggleable`, `triStateToggleable` and `selectableGroup`, and the semantics gaps (`liveRegion`, `stateDescription`, `clearAndSetSemantics`, `mergeDescendants`, `selected`), as [Interaction and semantics](../spec.md#interaction-and-semantics-compose-parity) designs them, over Raven's checked state, roles and announcements. The yardstick finds `selectable` in 2.2% of files, `toggleable` 1.8%, `selectableGroup` 1.7%, `liveRegion` 1.0%. No Raven change. Built after [Interaction: sources and indication](archive/0467-interaction-sources-and-indication.md), whose clickable they compose. From [Compose parity: interaction and semantics](archive/0441-compose-parity-interaction-and-semantics.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.selectable(selected, enabled, role, interactionSource, indication, onClick)`, `toggleable(value, enabled, role, interactionSource, indication, onValueChange)`, `triStateToggleable(state, …, onClick)` and `selectableGroup()` in Compose's package: a clickable with the accessible checked state (`Rwidget_set_accessible_checked`) and role, the group `R_ROLE_GROUP`. Tests through the test API's semantics matchers (`isSelected`, `isToggleable`, `assertIsOn`).
- [ ] `semantics { selected; stateDescription; liveRegion }`, `LiveRegionMode`, `clearAndSetSemantics { }` and `semantics(mergeDescendants = true) { }`: `selected` the checked state, `stateDescription` the accessible description, a live region announcing its text or description when it changes, and the clearing and merging naming the widget and hiding its descendants. Tests that a merged row reads as one name and that a live region announces once per change.
- [ ] Spec section 12: the row "No … `toggleable` or `selectable` modifiers" loses them; a row in for "selected" being Raven's checked state.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use it (a corpus file with a `selectableGroup` of `selectable` rows, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
