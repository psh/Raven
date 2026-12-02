---
status: open
---

# Direction: LayoutDirection, absolute alignment and padding

Right-to-left in Compose's terms, over Raven's mirror. Spec: [6: Right-to-left](../spec.md#right-to-left-phase-5) and section 12. Planned in [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md).

**Depends on:** [Layout: custom Layout and BoxWithConstraints](archive/0364-layout-custom-layout-and-boxwithconstraints.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `LayoutDirection` and `LocalLayoutDirection`, provided by each window from Raven's direction and updated on the locale's changed callback; an override through `CompositionLocalProvider` making the widgets composed inside set `Rwidget_set_direction` where they differ from their parent.
- [ ] `AbsoluteAlignment.Left`/`Right` and `Modifier.absolutePadding(left, right)`, swapped under right-to-left so they stay absolute.
- [ ] `Placeable.place` un-mirrored in a right-to-left `Layout`, `placeRelative` following the mirror; `DrawScope.layoutDirection`.
- [ ] `RavenLocale.layoutDirection = Auto | Ltr | Rtl` (`Rset_layout_direction`).
- [ ] Tests: a Row, padding and `Alignment.End` under both directions, absolute alignment and padding staying put, an overridden subtree, `place` against `placeRelative`.
- [ ] The spec's sections checked against what was built.
