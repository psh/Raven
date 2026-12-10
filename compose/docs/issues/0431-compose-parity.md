---
status: open
wayfinder: map
---

# Compose parity

## Destination

Ordinary Compose code, Foundation and the everyday parts of Material 3, compiles against
compose-raven with its imports changed and behaves as a Compose developer expects. Where it
can't, the difference is a decision recorded in [spec section 12](../spec.md#12-differences-from-compose),
not an accident. [Raven API coverage](../api-coverage.md) measured the other direction (how much of
Raven compose-raven reaches: all of what it can use, on 2026-12-09); this map measures from
Compose's side. Each **area** below is designed into `compose/docs/spec.md` and its implementation
tickets filed in the tracker, in this order; an area not worth building is ruled out of scope
instead. This map files the implementation tickets; it doesn't build them. Charted on 2026-12-09
from a survey of compose-raven's public API against Compose's, with section 12 refreshed the same day.

| Area | What typical Compose code reaches for and doesn't find | Ticket |
|---|---|---|
| 0. A yardstick | real Compose code to compile against compose-raven, so the gaps are counted, not guessed | [0432](0432-compose-parity-a-yardstick.md) |
| 1. Layout | `Arrangement.Center`, `End`, `Bottom`, `SpaceBetween`, `SpaceAround`, `SpaceEvenly`; `fillMaxWidth(fraction)`, `aspectRatio`, `wrapContentSize`, `required*`, `zIndex` | [0433](0433-compose-parity-layout-arrangements-and-sizes.md) |
| 2. Modifiers that draw | `background`, `border`, `clip(shape)`, `shadow`, `blur`, `rotate`, `scale`, `drawBehind`, `drawWithContent`; padding's place in the chain | [0434](0434-compose-parity-modifiers-that-draw.md) |
| 3. Measuring | `onSizeChanged`, `onGloballyPositioned`, intrinsics, `Modifier.layout`, `SubcomposeLayout` | [0435](0435-compose-parity-measuring.md) |
| 4. Text | `AnnotatedString` and `SpanStyle`, `TextFieldValue`, multi-line `TextField`, its `label`, `supportingText`, `prefix` and `suffix`, `BasicTextField`, `OutlinedTextField` | [0436](0436-compose-parity-text.md) |
| 5. Animation | `AnimatedContent`, `Crossfade`, `animateContentSize`, `updateTransition`, `rememberInfiniteTransition`, `animateEnterExit` | [0437](0437-compose-parity-animation.md) |
| 6. Drawing and colour | `Path` in `Canvas`, `ImageVector`, any `Shape`, `LocalContentColor` | [0438](0438-compose-parity-drawing-and-colour.md) |
| 7. Material 3 | whether compose-raven offers Material 3's vocabulary (`MaterialTheme`, `Scaffold`, `TopAppBar`, `Card`, `AlertDialog`, `IconButton`, chips…), and how | [0439](0439-compose-parity-material-3.md) |

## Notes

- Domain: the Compose runtime over Raven's retained widget tree, one Raven widget per composable.
  Vocabulary is in `compose/GLOSSARY.md`; keep it current as terms resolve.
- Skills: grilling tickets call `grilling` + `domain-modeling`; call `codebase-design` for anything
  that changes the binding layer (modifiers that draw, measuring, text fields).
- **The modifier question comes first.** Compose's modifiers draw and size the element they're
  chained on; compose-raven's become properties of the one widget a composable owns. Whether a
  `background` or a `border` becomes a property of that widget, a wrapper widget compose-raven
  adds, or a `Surface` the app writes decides areas 2 and 6, and shapes 1 and 3.
- Standing preference: **favour Compose conventions and ergonomics.** Names, parameter shapes,
  defaults and behaviour follow Compose; where Raven differs, compose-raven adapts, and section 12
  records the difference.
- Standing preference: **keep it slim.** The smallest design that works; a gap the yardstick
  doesn't find in real code may be ruled out of scope rather than designed.
- **Raven changes are allowed** when small: one commit each on `compose-raven` with a C test, the
  bindings regenerated, an entry in spec section 11, and an on-hold upstream ticket.
- **Implementation tickets**: ordinary tracker tickets (no `wayfinder:` field), each linking its
  spec section, with Deliverables, built in sequence after the last ticket closed before this map,
  [samples/sqlite-browser: lay the diagram out in layers](archive/0428-samples-sqlite-browser-layered-diagram-layout.md).
  Decision tickets block only within their area, so the design can run ahead of the build.
- **Each area is proved** by the yardstick: the code it named compiles and runs, or by a sample
  where one fits.
- Keep section 12 in step: a row comes out when its gap closes, and one goes in for each
  difference an area decides to keep.
- Nothing is released beyond the local machine: research branches stay local and unpushed.

## Decisions so far

<!-- the index: one line per closed ticket -->

## Not yet specified

- Smaller gaps in section 12 that no area takes yet: `ScrollState.maxValue` and
  `isScrollInProgress`; `PagerState`'s offsets; `KeyboardOptions` and the IME actions;
  `clearAndSetSemantics` and `mergeDescendants`; `onPreviewKeyEvent`; `FocusManager.moveFocus`;
  `TooltipArea` with a composable tooltip; `FlowColumn` and `FlowRow`'s second arrangement;
  `ContentScale.Inside`, `FillWidth` and `FillHeight`; `stringArrayResource` and qualifiers other
  than language. The yardstick decides which of them join an area.

## Out of scope

- **Compose's Android-only surface**: `WindowInsets`, the IME's insets, the system back gesture,
  `Activity` and `Context`. compose-raven targets macOS, Linux and Windows.
- **Raven's own widgets with no Compose counterpart** (charts, `PdfView`, `MapView`, `CodeEditor`,
  `NodeGraph`, `DockArea`…): they are compose-raven extras, already bound, and stay as they are.
- **Pixel-identical rendering**: Raven draws, not Skia; parity is in API and behaviour, not pixels.
