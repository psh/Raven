---
status: closed
wayfinder: map
---

# Compose parity

> **Closed (2026-12-10).** Every decision ticket is resolved and the fog is empty: the way is charted
> for everything but Material, whose two tickets, [Compose parity: Material 3](../on-hold/0439-compose-parity-material-3.md)
> and [Compose parity: Material Icons](0449-compose-parity-material-icons.md), are on hold and
> restart as an effort of their own. What is left is the implementation tickets linked below, built
> in sequence.

## Destination

Ordinary Compose code, Foundation and the everyday parts of Material 3, compiles against
compose-raven with its imports changed and behaves as a Compose developer expects. Where it
can't, the difference is a decision recorded in [spec section 12](../../spec.md#12-differences-from-compose),
not an accident. [Raven API coverage](../../api-coverage.md) measured the other direction (how much of
Raven compose-raven reaches: all of what it can use, on 2026-12-09); this map measures from
Compose's side. Each **area** below is designed into `compose/docs/spec.md` and its implementation
tickets filed in the tracker, in this order; an area not worth building is ruled out of scope
instead. This map files the implementation tickets; it doesn't build them. Charted on 2026-12-09
from a survey of compose-raven's public API against Compose's, with section 12 refreshed the same day.

In the order the [yardstick](../archive/0432-compose-parity-a-yardstick.md) found, by **reach** (the
mean share of a corpus's files that use a gap):

| Order | Area | Reach | Ticket |
|---|---|---:|---|
| 0 | A yardstick: real code to count the gaps in | done | [Compose parity: a yardstick](../archive/0432-compose-parity-a-yardstick.md) |
| 1 | Modifiers that draw: `background`, `border`, `clip(shape)`, `shadow`, `rotate`, `scale`, `drawBehind`, `composed {}` | 25.6% | [Compose parity: modifiers that draw](../archive/0434-compose-parity-modifiers-that-draw.md) |
| 2 | Material 3, its theme first: `MaterialTheme`'s colours and type, then `IconButton`, `TopAppBar`, `Card`… | 28.1% | [Compose parity: Material 3](../on-hold/0439-compose-parity-material-3.md) (on hold) |
| 3 | Drawing and colour, icons first: `ImageVector`, `Icon(imageVector)`, `vectorResource`, `LocalContentColor`, `Path` | 20.6% | [Compose parity: drawing and colour](../archive/0438-compose-parity-drawing-and-colour.md) |
| 4 | Layout: `aspectRatio`, `fillMax*(fraction)`, the arrangements, `weight(fill)`, `matchParentSize` | 14.6% | [Compose parity: layout, arrangements and sizes](../archive/0433-compose-parity-layout-arrangements-and-sizes.md) |
| 5 | Scrolling and lazy lists: `verticalScroll`, `contentPadding`, scrollbars, scroll state | 11.5% | [Compose parity: scrolling and lazy lists](../archive/0440-compose-parity-scrolling-and-lazy-lists.md) |
| 6 | Text: `maxLines` and `TextOverflow`, `AnnotatedString`, `TextFieldState` | 11.9% | [Compose parity: text](../archive/0436-compose-parity-text.md) |
| 7 | Interaction and semantics: `MutableInteractionSource`, `selectable`, `toggleable`, `clearAndSetSemantics` | 13.3% | [Compose parity: interaction and semantics](../archive/0441-compose-parity-interaction-and-semantics.md) |
| 8 | Animation: `AnimatedContent`, `animateContentSize`, `Crossfade` | 8.3% | [Compose parity: animation](../archive/0437-compose-parity-animation.md) |
| 9 | Measuring, slimmed: `Modifier.layout`, `onSizeChanged`, `IntrinsicSize` | 2.1% | [Compose parity: measuring](../archive/0435-compose-parity-measuring.md) |

Alongside, at any point:

| Item | Reach | Ticket |
|---|---:|---|
| Opt-in and preview annotations that do nothing (implementation, no design) | 18.4% | [Compose parity: opt-in and preview annotations](../archive/0444-compose-parity-opt-in-and-preview-annotations.md) |
| Small fills: `Dp.Hairline`, named colours, `lerp`, `luminance` (implementation, no design) | 11.5% | [Compose parity: small fills](../archive/0445-compose-parity-small-fills.md) |
| Platform shims: `isSystemInDarkTheme`, `rememberWindowState(width, height)`, `getString`, `Clipboard` | part of 9.3% | [Compose parity: platform shims](../archive/0443-compose-parity-platform-shims.md) |
| A zero-insets `WindowInsets` | 3.7% | [Compose parity: a zero-insets WindowInsets](../archive/0442-compose-parity-a-zero-insets-windowinsets.md) |
| Rotation: `rotate` and `graphicsLayer`'s `rotationZ`, a renderer change in Raven | part of 25.6% | [Compose parity: rotation](../archive/0446-compose-parity-rotation.md) |
| Rounded clipping: `clip(shape)` to a rounded rectangle, a renderer change in Raven | part of 25.6% | [Compose parity: rounded clipping](../archive/0447-compose-parity-rounded-clipping.md) |
| Material Icons: `Icons.Default`, `Icons.Filled` and the rest as `ImageVector`s (off hold 2026-12-10 as a map of its own) | 10.9% | [Compose parity: Material Icons](0449-compose-parity-material-icons.md) |
| Dividers and Surface: `HorizontalDivider(thickness)`, `Surface(onClick, tonalElevation)` | 5.1% | [Compose parity: dividers and Surface](../archive/0486-compose-parity-dividers-and-surface.md) |
| `drawWithContent`: drawing over a composable's content | 1.0% | [Compose parity: drawWithContent](../archive/0487-compose-parity-drawwithcontent.md) |
| The rare gaps: `onPreviewKeyEvent`, `TooltipArea`, `FlowColumn`, `ContentScale` modes, `stringArrayResource` | under 0.5% | [Compose parity: the rare gaps](../archive/0488-compose-parity-the-rare-gaps.md) |

## Notes

- Domain: the Compose runtime over Raven's retained widget tree, one Raven widget per composable.
  Vocabulary is in `compose/GLOSSARY.md`; keep it current as terms resolve.
- Skills: grilling tickets call `grilling` + `domain-modeling`; call `codebase-design` for anything
  that changes the binding layer (modifiers that draw, measuring, text fields).
- **The modifier question is settled**: drawing modifiers draw in **decorations**, hidden
  `Border`s around a composable's own widget, each element of the chain acting on the layer it
  sits in ([Compose parity: modifiers that draw](../archive/0434-compose-parity-modifiers-that-draw.md)).
  Later areas build on that: an indication, a shape or a size animation is a decoration's or a
  layer's.
- Standing preference: **favour Compose conventions and ergonomics.** Names, parameter shapes,
  defaults and behaviour follow Compose; where Raven differs, compose-raven adapts, and section 12
  records the difference.
- Standing preference: **keep it slim.** The smallest design that works; a gap the yardstick
  doesn't find in real code may be ruled out of scope rather than designed.
- **A Raven change keeps Raven's behaviour by default** (the user's rule, 2026-12-10): every new
  setting's default is what Raven does now, so no existing layout, XML document or binding changes.
- **Raven changes are allowed** when small: one commit each on `compose-raven` with a C test, the
  bindings regenerated, an entry in spec section 11, and an on-hold upstream ticket.
- **Implementation tickets**: ordinary tracker tickets (no `wayfinder:` field), each linking its
  spec section, with Deliverables, built in sequence after the last ticket closed before this map,
  [samples/sqlite-browser: lay the diagram out in layers](../archive/0428-samples-sqlite-browser-layered-diagram-layout.md).
  Decision tickets block only within their area, so the design can run ahead of the build.
- **Each area is proved** by the yardstick: rerun its scan (`run.sh` on the branch
  `research/compose-parity-yardstick`; the area's reach falls to the differences it keeps), and
  lift a few of the files the scan lists for the area into a compose-raven sample, imports changed,
  built and run.
- Keep section 12 in step: a row comes out when its gap closes, and one goes in for each
  difference an area decides to keep.
- Nothing is released beyond the local machine: research branches stay local and unpushed.
- **Material 3 is on hold** (2026-12-10): the aim for now is a familiar Compose experience in
  compose-raven's own vocabulary, not a bridge to Material. Areas skip `MaterialTheme` and Material's
  components and move on to the next in order; [Compose parity: Material 3](../on-hold/0439-compose-parity-material-3.md)
  comes off hold when that is in place. [Compose parity: Material Icons](0449-compose-parity-material-icons.md)
  is on hold beside it, and can come off hold on its own. *Since*: it came off hold on 2026-12-10
  as a map of its own, and was charted by 2026-12-13, closing with four build tickets.

## Decisions so far

<!-- the index: one line per closed ticket -->

- [Compose parity: a yardstick](../archive/0432-compose-parity-a-yardstick.md): four permissively licensed Compose code bases (816 files) scanned against compose-raven's API; two thirds of files reach a gap. Ranked by reach, the areas run modifiers that draw, Material 3 (mostly its theme), drawing and colour (mostly icons), layout, then the rest; it proposed scrolling and lazy lists and interaction and semantics as areas, and annotations, small fills, platform shims and a zero-insets `WindowInsets` as small tickets.
- [Compose parity: modifiers that draw](../archive/0434-compose-parity-modifiers-that-draw.md): `background`, `border`, `shadow` and `drawBehind` draw in **decorations**, hidden `Border`s compose-raven puts around a composable's widget, one per run of drawing modifiers, each chain element acting on the layer it sits in; input by chain position, identity on the widget; `scale` on the render transform, `composed {}` expanded, `clip(shape)` rectangular, `Surface` unchanged. Built by [Modifiers that draw: decorations](../archive/0448-modifiers-that-draw-decorations.md); opened rotation and rounded clipping.
- [Compose parity: drawing and colour](../archive/0438-compose-parity-drawing-and-colour.md): `ImageVector` (with `Icon(imageVector)`) drawn by writing it out as SVG for Raven's reader; `LocalContentColor` always readable, colouring `Text` and `Icon` only when provided; `Path`, `drawPath`, `SolidColor` and linear gradients by the same route; `RoundedCornerShape`'s percent forms. No bundled icons for now: Material Icons put on hold beside Material 3. Built by four Drawing and colour tickets, [ImageVector](../archive/0450-drawing-and-colour-imagevector.md) first.
- [Compose parity: layout, arrangements and sizes](../archive/0433-compose-parity-layout-arrangements-and-sizes.md): every arrangement, `FlowRow`'s line spacing and alignment, `fillMax*(fraction)`, `weight(fill = false)` and `matchParentSize` through one Raven change (a panel's justify and three slot settings, each defaulting to Raven's behaviour now); `wrapContentSize` and `aspectRatio` as size layers beside decorations; `required*`, `zIndex` and the rest ruled out. Built by [Raven: justify, line spacing and slot sizes](../archive/0454-raven-justify-line-spacing-and-slot-sizes.md), then [Layout: arrangements, fractions and weights](../archive/0456-layout-arrangements-fractions-and-weights.md) and [Layout: size layers](../archive/0457-layout-size-layers.md).
- [Compose parity: scrolling and lazy lists](../archive/0440-compose-parity-scrolling-and-lazy-lists.md): `verticalScroll` and `horizontalScroll` as scroll layers beside size layers; Compose's scrollbars compile and draw nothing, Raven's own bar showing; `contentPadding` and `fillParentMax*` through change 41, widened with a ScrollBox content padding; the scroll state members polled per frame; staggered grids, snapping and `reverseLayout` ruled out. Built by [Scrolling: scroll layers and scrollbars](../archive/0458-scrolling-scroll-layers-and-scrollbars.md) and [Scrolling: content padding and scroll state](../archive/0459-scrolling-content-padding-and-scroll-state.md).
- [Compose parity: text](../archive/0436-compose-parity-text.md): `maxLines`/`overflow`, `AnnotatedString` (styled spans on Markdown's run model) and an input's selection (for `TextFieldValue` and `TextFieldState`) through one Raven change, 42; `BasicTextField` frameless with its `decorationBox`, `KeyboardOptions` and every IME action on Raven's input type and return key, and `em`, with no Raven change; the multi-line field and Material's slots ruled out for now. Built by [Raven: line limits, styled spans and an input's selection](../archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md), then [Text: maxLines, AnnotatedString and em](../archive/0462-text-maxlines-annotatedstring-and-em.md), [Text fields: TextFieldValue, TextFieldState and BasicTextField](../archive/0463-text-fields-textfieldvalue-textfieldstate-and-basictextfield.md) and [Text fields: KeyboardOptions and IME actions](../archive/0464-text-fields-keyboardoptions-and-ime-actions.md).
- [Compose parity: interaction and semantics](../archive/0441-compose-parity-interaction-and-semantics.md): interaction sources fed from Raven's events; a default indication (hover and press shades in a decoration); `selectable`, `toggleable` and `selectableGroup` from clickable and Raven's checked state; live regions, `stateDescription`, clearing and merging built in compose-raven; `moveFocus(Next | Previous)` through one small Raven change, 43. Built by [Raven: moving focus](../archive/0465-raven-moving-focus.md), [Interaction: sources and indication](../archive/0467-interaction-sources-and-indication.md), [Interaction: selectable, toggleable and semantics](../archive/0468-interaction-selectable-toggleable-and-semantics.md) and [Focus: moveFocus and focusProperties](../archive/0469-focus-movefocus-and-focusproperties.md).
- [Compose parity: animation](../archive/0437-compose-parity-animation.md): `AnimatedContent` (with `SizeTransform`) and `Crossfade` on `AnimatedVisibility`'s machinery; `animateContentSize` as a size layer; infinite transitions, the named easings and the other `animate*AsState` in pure Kotlin; `updateTransition` and `animateEnterExit` left out for now, shared elements ruled out. No Raven change. Built by [Animation: AnimatedContent and Crossfade](../archive/0470-animation-animatedcontent-and-crossfade.md), [Animation: animateContentSize](../archive/0471-animation-animatecontentsize.md) and [Animation: infinite transitions and fills](../archive/0472-animation-infinite-transitions-and-fills.md).
- [Compose parity: measuring](../archive/0435-compose-parity-measuring.md): `onSizeChanged` and `onGloballyPositioned` read after layout, only where asked; `Modifier.layout` as a layout layer; `IntrinsicSize` as the widget's own size, unstretched; `SubcomposeLayout`, `Layout(contents)` and alignment lines ruled out. No Raven change. Built by [Measuring: onSizeChanged and onGloballyPositioned](../archive/0473-measuring-onsizechanged-and-ongloballypositioned.md) and [Measuring: Modifier.layout and IntrinsicSize](../archive/0474-measuring-modifier-layout-and-intrinsicsize.md).
- [Compose parity: platform shims](../archive/0443-compose-parity-platform-shims.md): `isSystemInDarkTheme` from the desktop's dark mode, and `dismissOnClickOutside` (Compose's default on), through one Raven change, 44; the window overloads, `getString` outside composition, `Clipboard`/`ClipEntry` without AWT, and a no-op keyboard controller with no Raven change. Built by [Raven: the desktop's dark mode and dialogs dismissed from outside](../archive/0475-raven-the-desktops-dark-mode-and-dialogs-dismissed-from-outside.md), [Platform shims: dark theme, windows and dialogs](../archive/0477-platform-shims-dark-theme-windows-and-dialogs.md) and [Platform shims: strings, clipboard and keyboard](../archive/0478-platform-shims-strings-clipboard-and-keyboard.md).
- [Compose parity: a zero-insets WindowInsets](../archive/0442-compose-parity-a-zero-insets-windowinsets.md): Compose's whole insets API with every system inset zero, as desktop Compose has it, and an app's own insets working; insets as behaviour stay out of scope. Built by [Window insets: zero on the desktop](../archive/0479-window-insets-zero-on-the-desktop.md).
- [Compose parity: rotation](../archive/0446-compose-parity-rotation.md): only images and icons turn, through one small Raven change (45) on Raven's existing rotated image draw; `DrawScope.rotate` with no Raven change; other composables ignore `rotate` with a warning, and layout and input stay unturned. Built by [Raven: image rotation](../archive/0480-raven-image-rotation.md) and [Rotation: images, icons and DrawScope](../archive/0482-rotation-images-icons-and-drawscope.md).
- [Compose parity: rounded clipping](../archive/0447-compose-parity-rounded-clipping.md): `clip(shape)` and `Surface(shape)` cut their content to rounded corners (four radii) or a circle, through one Raven renderer change (46): clip radii in the draw instance and every backend's shader, one rounded clip at a time. Built by [Raven: rounded clipping](../archive/0483-raven-rounded-clipping.md) and [Rounded clipping: clip(shape) and Surface](../archive/0485-rounded-clipping-clip-and-surface.md).
- [Compose parity: dividers and Surface](../archive/0486-compose-parity-dividers-and-surface.md): divider `thickness` through a tiny Raven change (47); `Surface`'s `onClick`, `selected` and `checked` overloads on the interaction design; `tonalElevation` ignored. Built by [Raven: separator thickness](../archive/0489-raven-separator-thickness.md) and [Dividers and Surface: thickness and clickable surfaces](../archive/0491-dividers-and-surface-thickness-and-clickable-surfaces.md).
- [Compose parity: drawWithContent](../archive/0487-compose-parity-drawwithcontent.md): drawn in two decorations, behind and over the own widget, the lambda split at `drawContent()`; `drawWithCache` remembered; no Raven change. Built by [Drawing: drawWithContent and drawWithCache](../archive/0492-drawing-drawwithcontent-and-drawwithcache.md).
- [Compose parity: the rare gaps](../archive/0488-compose-parity-the-rare-gaps.md): `onPreviewKeyEvent` through a small Raven key filter (48); `TooltipArea` and `BasicTooltipBox` on `Popup`; `FlowColumn`, the other `ContentScale`s, `stringArrayResource` and other qualifiers kept as differences. Built by [Raven: a window's key filter](../archive/0493-raven-a-windows-key-filter.md), [Keys: onPreviewKeyEvent](../archive/0495-keys-onpreviewkeyevent.md) and [Tooltips: TooltipArea and BasicTooltipBox](../archive/0496-tooltips-tooltiparea-and-basictooltipbox.md).

## Not yet specified

<!-- Empty since 2026-12-10: the rare gaps, the dividers and Surface, and drawWithContent graduated
into tickets; Material 3's long tail moved into the on-hold Compose parity: Material 3. -->

## Out of scope

- **Compose's Android-only surface**: insets as behaviour (system bars and the IME taking room),
  the system back gesture, `Activity` and `Context`. compose-raven targets macOS, Linux and Windows;
  the insets API itself is in scope, every system inset zero
  ([Compose parity: a zero-insets WindowInsets](../archive/0442-compose-parity-a-zero-insets-windowinsets.md)).
- **Raven's own widgets with no Compose counterpart** (charts, `PdfView`, `MapView`, `CodeEditor`,
  `NodeGraph`, `DockArea`…): they are compose-raven extras, already bound, and stay as they are.
- **Pixel-identical rendering**: Raven draws, not Skia; parity is in API and behaviour, not pixels.
- **The `Modifier.Node` API** (`ModifierNodeElement`, `DrawModifierNode`…): compose-raven's
  modifiers are widget properties, so a node API has nothing to attach to
  ([Compose parity: a yardstick](../archive/0432-compose-parity-a-yardstick.md)).
- **Skia and AWT interop** (`toComposeImageBitmap`, `toAwtImage`, `skiaCanvas`, `awtTransferable`):
  Raven is neither ([Compose parity: a yardstick](../archive/0432-compose-parity-a-yardstick.md)).
- **Haptics and predictive back**: Android-only, as above.
- **`Modifier.blur`**: no corpus reaches it, and Raven's `BackgroundBlur` blurs what is behind a
  widget, not the widget ([Compose parity: modifiers that draw](../archive/0434-compose-parity-modifiers-that-draw.md)).
