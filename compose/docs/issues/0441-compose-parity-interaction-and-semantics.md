---
status: open
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: null
---

# Compose parity: interaction and semantics

## Question

How compose-raven offers Compose's interaction state and semantics: `MutableInteractionSource` and `collectIsHoveredAsState` (and pressed, focused), `clickable(role, indication, interactionSource, onClickLabel)`, `LocalIndication`, `selectable`, `toggleable` and `selectableGroup`, `focusProperties`, and the semantics `liveRegion`, `stateDescription`, `clearAndSetSemantics` and `mergeDescendants` (13% of files; a third of KotlinConf's). Whether Raven's widgets can report hover, press and focus as interactions (section 12 has explicit hovered and pressed colours instead), and what Raven's accessibility tree takes. After the modifiers that draw, whose design an indication follows. From [Compose parity](0431-compose-parity.md), proposed by [Compose parity: a yardstick](archive/0432-compose-parity-a-yardstick.md).
