---
status: closed
---

# Direction: LayoutDirection, absolute alignment and padding

Right-to-left in Compose's terms, over Raven's mirror. Spec: [6: Right-to-left](../spec.md#right-to-left-phase-5) and section 12. Planned in [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md).

**Depends on:** [Layout: custom Layout and BoxWithConstraints](archive/0364-layout-custom-layout-and-boxwithconstraints.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `LayoutDirection` and `LocalLayoutDirection`, provided by each window from Raven's direction and updated on the locale's changed callback; an override through `CompositionLocalProvider` making the widgets composed inside set `Rwidget_set_direction` where they differ from their parent.
- [x] `AbsoluteAlignment.Left`/`Right` and `Modifier.absolutePadding(left, right)`, swapped under right-to-left so they stay absolute.
- [x] `Placeable.place` un-mirrored in a right-to-left `Layout`, `placeRelative` following the mirror; `DrawScope.layoutDirection`.
- [x] `RavenLocale.layoutDirection = Auto | Ltr | Rtl` (`Rset_layout_direction`).
- [x] Tests: a Row, padding and `Alignment.End` under both directions, absolute alignment and padding staying put, an overridden subtree, `place` against `placeRelative`.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`LocalLayoutDirection`** (`raven.compose.ui.platform`), provided by each window from the host's direction, which follows Raven (`Rget_layout_direction`) at start, on `Rlocale_set_changed_callback` and when `RavenLocale.layoutDirection` changes. An override with `CompositionLocalProvider` makes the widgets composed inside set `Rwidget_set_direction` where they differ from their parent widget (`RavenWidget` compares with an internal local, `LocalWidgetDirection`, provided around a widget whose direction differs).
- **`AbsoluteAlignment`** (`Left`, `Right`, `TopLeft` … `BottomRight`) and **`Modifier.absolutePadding(left, top, right, bottom)`**: folded with an absolute flag and absolute amounts, swapped in `resolve` when the parent is right-to-left, so Raven's mirror puts them back.
- **`Placeable.place`** un-mirrored in a right-to-left `Layout` (built with 0364), `placeRelative` following the mirror; **`DrawScope.layoutDirection`**.
- **`RavenLocale.layoutDirection = LocaleDirection.Auto | Ltr | Rtl`** (`Rset_layout_direction`); the rest of `RavenLocale` comes with the localisation ticket.
- **Tests**: `DirectionTest` (4): a Row, `padding(start)`, `Alignment.End`, `AbsoluteAlignment.Left` and `absolutePadding` under both directions; an overridden subtree with `place` against `placeRelative`; `RavenLocale` setting the windows' direction and `LocalLayoutDirection` following. Every module's `macosArm64Test` passes.

Found on the way: Raven's windows' direction (`g_direction` in `src/widget/direction.c`) survives `Rshutdown`, so the test sets it back before it ends; nothing in compose-raven depends on it otherwise.
