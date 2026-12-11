---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: the rare gaps

## Question

Which of section 12's rarest gaps compose-raven closes and which it keeps as differences: `onPreviewKeyEvent` (0.3% of files; a key seen by ancestors before the focused widget), `TooltipArea` with a composable tooltip (0.2%; today `Modifier.tooltip` takes text), and, reached by no corpus, `FlowColumn`, `ContentScale.Inside`, `FillWidth` and `FillHeight`, and `stringArrayResource` with resource qualifiers other than language. For each: what Raven offers (a key pre-dispatch, a tooltip holding a widget, a wrap box down the page, the image's fit modes), whether it is a small fill, a Raven change, or a section 12 row. From [Compose parity](../maps/0431-compose-parity.md), graduated from its fog.

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 7, Keys and tooltips](../../spec.md#keys-and-tooltips-compose-parity) with
[section 11, change 48](../../spec.md#11-required-raven-changes), and filed as
[Raven: a window's key filter](../0493-raven-a-windows-key-filter.md) (its upstream proposal
[on hold](../on-hold/0494-propose-a-windows-key-filter-upstream.md)),
[Keys: onPreviewKeyEvent](../0495-keys-onpreviewkeyevent.md) and
[Tooltips: TooltipArea and BasicTooltipBox](../0496-tooltips-tooltiparea-and-basictooltipbox.md).

- **`onPreviewKeyEvent`**: a small Raven key filter, none by default, through which compose-raven
  tunnels the preview handlers root to leaf; the one way to catch a key before a `TextField`.
- **Composable tooltips** (`TooltipArea`, `BasicTooltipBox`) on `Popup` and hover, no Raven change;
  Material's `TooltipBox` waits with Material 3.
- **Kept as differences**, no corpus reaching them: `FlowColumn`, `ContentScale.Inside`,
  `FillWidth`, `FillHeight`, `stringArrayResource`, qualifiers other than language.
