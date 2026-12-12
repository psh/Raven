---
status: closed
---

# Interaction: selectable, toggleable and semantics

Build `selectable`, `toggleable`, `triStateToggleable` and `selectableGroup`, and the semantics gaps (`liveRegion`, `stateDescription`, `clearAndSetSemantics`, `mergeDescendants`, `selected`), as [Interaction and semantics](../../spec.md#interaction-and-semantics-compose-parity) designs them, over Raven's checked state, roles and announcements. The yardstick finds `selectable` in 2.2% of files, `toggleable` 1.8%, `selectableGroup` 1.7%, `liveRegion` 1.0%. No Raven change. Built after [Interaction: sources and indication](0467-interaction-sources-and-indication.md), whose clickable they compose. From [Compose parity: interaction and semantics](0441-compose-parity-interaction-and-semantics.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.selectable(selected, enabled, role, interactionSource, indication, onClick)`, `toggleable(value, enabled, role, interactionSource, indication, onValueChange)`, `triStateToggleable(state, …, onClick)` and `selectableGroup()` in Compose's package: a clickable with the accessible checked state (`Rwidget_set_accessible_checked`) and role, the group `R_ROLE_GROUP`. Tests through the test API's semantics matchers (`isSelected`, `isToggleable`, `assertIsOn`).
- [x] `semantics { selected; stateDescription; liveRegion }`, `LiveRegionMode`, `clearAndSetSemantics { }` and `semantics(mergeDescendants = true) { }`: `selected` the checked state, `stateDescription` the accessible description, a live region announcing its text or description when it changes, and the clearing and merging naming the widget and hiding its descendants. Tests that a merged row reads as one name and that a live region announces once per change.
- [x] Spec section 12: the row "No … `toggleable` or `selectable` modifiers" loses them; a row in for "selected" being Raven's checked state.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use it (a corpus file with a `selectableGroup` of `selectable` rows, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **Selection modifiers** (`foundation.selection`): `selectable`, `toggleable` and `triStateToggleable`, each with and without `interactionSource` and `indication`. Each is `semantics { selected }` or `semantics { toggleableState }` before a `clickable`, so it has the default indication and emits into its source. `selectableGroup()` is the group role.
- **Semantics** (`ui.semantics`):
  - New properties: `selected`, `stateDescription` and `liveRegion` with `LiveRegionMode`.
  - `ToggleableState.Indeterminate`, which Raven reads as off.
  - `semantics(mergeDescendants = true)` and `clearAndSetSemantics`.
- **Raven's states**:
  - The checked state is `toggleableState`'s, else `selected`'s.
  - The description is `accessibleDescription`, else `stateDescription`.
  - A panel with no role of its own (a `Row`, a `Box`) is given a checkbox's, a radio button's or a group's role when it toggles, is selectable, merges or clears. Raven exposes no role-less widget, so screen readers would not find it otherwise.
- **Merged, cleared and live nodes** are read once a frame, as the host's `semanticNodes`:
  - A merged node names itself from its descendants' texts and descriptions, joined with commas.
  - Merged and cleared nodes hide each child's outermost widget, and show them again when the merging goes.
  - A live region announces its text when it changes, never on first showing.
- **Test API**:
  - `raven_driver.h` is in compose's bindings; a node's accessible states are read by walking its window's accessible tree.
  - New matchers `isOn`, `isOff`, `isSelected`, `isNotSelected` and `isSelectable`; `isToggleable` also matches a toggleable node.
  - New assertions `assertIsOn`, `assertIsOff`, `assertIsSelected`, `assertIsNotSelected` and `assertIsToggleable`.
  - `fetchChecked` reads any checkable node.
- **Tests**:
  - `SelectionTest` (5): selectable tabs in a group, a toggleable switch, a tri-state toggleable, a merged row's name following a changed text with its descendants hidden, and clearing taken back.
  - `SemanticsCallsTest` gains 2: a live region announcing once per change, assertively, and nothing on first showing; and `stateDescription` as the description.
  - The full compose run: 1,259 tests, none failing.
- **Yardstick**: every symbol above is present; files with any gap 53.1% → 50.2%.
