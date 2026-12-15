# Compose parity: requirements for an original sample

An ongoing record, one section per [Compose parity](roadmap.md#8-compose-parity) implementation
ticket, of **how real apps use the feature the ticket builds**, taken from the yardstick's corpora
([Compose parity: a yardstick](issues/archive/0432-compose-parity-a-yardstick.md)). It stands in for
the tickets' "lift a few corpus files into a sample" deliverable: no corpus code is copied into this
repository. A later grilling or ideation session reads it to design an **original** sample that
captures the essence of what the corpora do, written from scratch.

- **What goes in a section**: the patterns, in our own words (what is drawn, where in the chain,
  why the app wants it), each with the corpus files it was seen in as a reference, never their code;
  and what the original sample should show to prove the feature behaves as the corpora expect.
- **The corpora**, at the commits the yardstick pins: JetBrains' compose-multiplatform `examples/`
  (`cmp-examples`), chrisbanes' tivi, JetBrains' kotlinconf-app and Wavesonics' hammer-editor.
  Paths below are relative to each repository.
- **Each ticket adds its section** when it closes, beside the yardstick's rerun, and the sample
  session takes the sections built so far.

## Modifiers that draw: decorations

[Modifiers that draw: decorations](issues/archive/0448-modifiers-that-draw-decorations.md):
`background`, `border`, `shadow`, `drawBehind`, `scale` and `composed`. The yardstick's rerun took
the area from 25.6% of files to 3.4% (what is left is later tickets').

How the corpora use them:

- **Backgrounds from the theme, on screens and sections** (most of the 193 files using
  `background`): a whole screen or a scrolling column filled with the theme's background or
  surface-container colour, usually right after `fillMaxSize()`; tiles and list rows with a tile
  colour. In kotlinconf-app's screens (`app/ui-components`, `app/shared`) and hammer-editor's
  `composeUi`, often with the colour read from the app's own theme object rather than Material's.
- **Colour from data**: a small tag or label whose background comes from what it labels (a colour
  per tag source in hammer-editor's project statistics, `composeUi/.../projecthome/ProjectStatsUi.kt`),
  in a rounded or rectangle shape, padding inside it so the text sits within the colour.
- **Outlines on round and custom shapes**: a one-unit `border` in a pale stroke colour around a
  `CircleShape` avatar or icon button, and around buttons with the app's own corner shape
  (kotlinconf-app's `app/ui-components/.../Button.kt`, `OverlayIconButton.kt`, `HeaderToggleButton.kt`,
  `Switcher.kt`, `LargeSearchBar.kt`); hammer-editor outlines
  sections and inputs the same way, the border's colour from its theme.
- **Hairlines and rails drawn behind content** (`drawBehind`, 13 files): hammer-editor's design
  system (`composeUi/.../designsystem/HdHairlineSection.kt`, `HdHairlineGrid.kt`, `HdIndentRails.kt`,
  `HdEngravingPlaceholder.kt`) draws thin separator lines, a faint grid, and vertical rails marking
  indentation depth behind rows of content; kotlinconf-app draws a toggle's circle and a feedback
  form's decoration behind them (`app/ui-components/.../Toggle.kt`, `FeedbackForm.kt`).
- **Shadows on moving and floating things** (`shadow`, 3 files, all in cmp-examples'
  `graphics-2d`): a falling ball given a large soft shadow and then clipped to a circle
  (`fallingballs/Piece.kt`), and a panel filling the window, inset by padding, with a small rounded
  shadow, which reacts to the mouse moving over it (`visualeffects/WaveEffect.kt`, `HappyNY.kt`).
- **App-made modifiers with `composed`** (9 files): tivi's `common/ui/compose` builds a gradient
  scrim, a clickable variant, a modifier reporting when a composable's position in its parent
  changes (remembering the last one, `ui/Position.kt`), and a body width padded by the window's
  side insets (`Layout.kt`);
  hammer-editor builds a bottom-border and other border modifiers (`composeUi/.../bottomBorder.kt`,
  `borders.kt`) and an interactive row that tracks its own hover and press state
  (`designsystem/HdInteractiveRow.kt`, a surface tint on hover and a stronger one on press); cmp-examples' image viewer wraps input handling
  (`imageviewer/.../utils/EventUtils.kt`).
- **`scale`** is rare (most `.scale(` calls in the corpora scale a bitmap or a density, not a
  modifier): a picture or a control drawn larger or smaller without changing the layout.

What an original sample should show:

- A screen filled by a theme background, holding sections with their own surface colours, and
  rows whose tags are coloured by their data, with padding inside the colour.
- Round avatars and custom-shaped buttons outlined in a pale stroke, the outline following the
  corners; a rounded panel with a shadow, spaced by padding outside it, and a round moving piece
  with a soft shadow.
- Padding both sides of a background in one chain, so it is plain which padding the colour covers.
- A clickable whose padding is inside its background, taking clicks across the whole coloured
  area.
- A `drawBehind` drawing hairlines or indentation rails behind a list, redrawn when the state it
  reads changes.
- An app-made modifier written with `composed` that remembers something (a hover highlight, a
  debounced click), used on several composables.
- A control that scales its drawing (on hover or press) without moving its neighbours.

## Opt-in and preview annotations

[Compose parity: opt-in and preview annotations](issues/archive/0444-compose-parity-opt-in-and-preview-annotations.md):
Compose's opt-in markers and `@Preview`, accepted and doing nothing. The yardstick's rerun took
housekeeping from 18.4% of files to 0.5%.

How the corpora use them:

- **Opting in, at the file or the function**: an `@OptIn` of Material 3's, Foundation's or the
  layout's experimental marker on the composable that uses a newer component (a flow layout, a
  pager, a top app bar), and file-wide opt-ins where a screen uses several; hammer-editor and tivi
  opt in most, kotlinconf-app least.
- **Marking their own API**: an app's composable that wraps an experimental one marked with the
  same marker, so its callers opt in too.
- **Previews beside the composable**: an `@Preview` function per state of a component (light and
  dark, empty and filled); hammer-editor has them beside most of its components (70 files, 241
  previews), and kotlinconf-app's `app/ui-components` feeds its previews sample values through
  `@PreviewParameter` and a provider.

What an original sample should show: nothing of its own. It should simply keep its previews and
opt-ins as Compose code would write them, so they are seen to compile.

## Small fills

[Compose parity: small fills](issues/archive/0445-compose-parity-small-fills.md): `Dp.Hairline`,
the named colours, `Color.copy`, `hsl`/`hsv`, `lerp`, `luminance`, `compositeOver`, the `Dp` and
`TextUnit` arithmetic, `Size`/`Offset.Unspecified`, `CornerRadius`, `RoundRect` and `PaddingValues`'
`calculate*Padding`. The yardstick's rerun took the area from 11.5% of files to 2.0% (the rest are
the apps' own extensions).

How the corpora use them:

- **Hairlines** (`Dp.Hairline`, 105 uses, all in hammer-editor, about half in its design system and
  the rest across its screens): the width of a separator or an outline that should be as thin as
  the screen allows, on dividers, section borders and grid lines.
- **A colour made from another** (`copy(alpha = …)`, 154 uses across the corpora): a theme colour
  faded for a disabled state, a scrim, a pressed or hovered tint, or a secondary text colour.
- **Colours mixed and judged**: `lerp` between two colours for a state that changes gradually (a
  colour following a scroll or an animation), `luminance` to choose light or dark text over a
  colour the data gives (or whether the theme's surface is light at all), and `compositeOver` to
  flatten a translucent tint over a surface into one colour (tivi).
- **Lengths kept in range**: `coerceIn`/`coerceAtMost` and `max`/`min` on `Dp` for a size that
  follows the window but stays within bounds, and `lerp` on `Dp` for a size that changes with a
  scroll or an animation.
- **Padding read back**: `calculateStartPadding`/`calculateEndPadding` with the layout direction,
  mostly tivi's, to carry the system bars' insets or a scaffold's padding over to content placed
  by hand.

What an original sample should show:

- Hairline separators and outlines in a dense list or a grid.
- A disabled or pressed state drawn with a faded copy of a theme colour, and text whose colour is
  chosen by the luminance of a background the data gives.
- A colour and a size that change smoothly with a slider or a scroll, through `lerp`.
- A header lined up with list content by reading the content's start padding.

## Window insets

[Window insets: zero on the desktop](issues/archive/0479-window-insets-zero-on-the-desktop.md):
Compose's insets API, every system inset zero as on desktop Compose.

How the corpora use them (7 to 12 files in each corpus):

- **Padding a screen clear of the system** (`systemBars`, `statusBars`, `safeDrawing`): the top bar
  padded by the status bar, a screen's content by the system bars, often only on some sides
  (`only(WindowInsetsSides.Top)` for a header, `Horizontal` for a body).
- **The keyboard** (`ime`, `imePadding`): a text field or a bottom bar lifted above the on-screen
  keyboard.
- **Insets handed on**: a scaffold or a list given `contentWindowInsets`/`windowInsets` (often a
  hand-made `WindowInsets(...)`, or an app's own "none"), and insets added together (`add`) before
  being turned into padding.

What an original sample should show: a screen written as mobile-minded common code would write it
(a header padded by the status bar's insets on top, a body by the system bars' on the sides, a
field padded by the keyboard's), laid out on the desktop exactly as without them, and one panel
padded by the app's own `WindowInsets`, so the API is seen to work where an inset isn't zero.

## Infinite transitions and animation fills

[Animation: infinite transitions and fills](issues/archive/0472-animation-infinite-transitions-and-fills.md):
`rememberInfiniteTransition` with `animateFloat` and `animateColor`, `repeatable`,
`infiniteRepeatable`, Compose's named easings, `AnimationConstants`, the visibility thresholds, and
`animateIntAsState` and its kin. The yardstick's rerun took animation from 8.3% of files to 6.5%
(the rest is `AnimatedContent`, `Crossfade` and `animateContentSize`, later tickets').

How the corpora use them:

- **Something alive while it waits**: hammer-editor's design system pulses a status dot, its scale
  and alpha going back and forth for ever through `graphicsLayer` (`composeUi/.../designsystem/HdPulsingDot.kt`).
- **Decorative motion**: cmp-examples' visual effects turn, scale and fade words in a loop
  (`graphics-2d/.../visualeffects/RotatingWords.kt`); kotlinconf-app animates a celebration screen
  and a party animation, rotating what it draws (`app/.../screens/GoldenKodeeScreen.kt`,
  `components/PartyAnimation.kt`).
- **Named easings on tweens** (mostly cmp-examples, a few in kotlinconf-app): `EaseIn`, `EaseOut`,
  `EaseInOut` and `EaseOutCubic` on enter and exit and on value animations, chosen by name rather
  than as Bézier points.

What an original sample should show: a pulsing indicator (scale and alpha reversing for ever), a
looping decorative motion whose speed follows a slider, a colour cycling through an infinite
transition, and a counter that animates in whole numbers to a new value, with a few named easings
side by side on the same tween.

## ImageVector

[Drawing and colour: ImageVector](issues/archive/0450-drawing-and-colour-imagevector.md):
`ImageVector` and its builders, `rememberVectorPainter`, `Icon(imageVector)` and
`Image(imageVector)`, `materialIcon` and `materialPath`.

How the corpora use them:

- **Icons an app writes itself**: cmp-examples' image viewer writes each icon it needs as a file
  of its own with `materialIcon` and `materialPath` (`imageviewer/shared/.../icon/IconMenu.kt`,
  `IconMoreVert.kt`, `IconVisibility.kt` and others), rather than depending on the icon libraries;
  hammer-editor builds a dozen of its own with `ImageVector.Builder`.
- **Icons in buttons, bars and rows** (`Icon(imageVector)`, in all four corpora, most in
  hammer-editor): a vector icon beside a label or alone in an icon button, tinted by the content
  colour around it, often with a content description for screen readers.
- **Vectors as painters** (`rememberVectorPainter`, kotlinconf-app and hammer-editor): a vector
  handed to something that takes a `Painter`.

What an original sample should show: a handful of icons written in code with `materialIcon`
(including one with `autoMirror` that flips right to left), shown with `Icon` in buttons and rows
that change colour on hover and when disabled, the same vector shown in its own colours with
`Image` at two sizes, sharp at both.

## Bundled Material icons

[Icons: gallery sample and proof](issues/archive/0524-icons-gallery-sample-and-proof.md), over
[Compose parity: Material Icons](issues/maps/0449-compose-parity-material-icons.md): `Icons.Default`,
`Icons.Filled` and the rest from `compose-raven-material-icons-core`, the core set in five styles.

How the corpora use them:

- **A handful of core names, over and over**: `MoreVert` (11 files), `Search` (10), `Close`, `Add`
  (6 each), `AutoMirrored.Filled.ArrowBack` (5), then `Settings`, `Refresh`, `KeyboardArrowDown`
  and `Check`. Almost always Filled, through `Icons.Default` or `Icons.Filled`.
- **Top bars and menus**: a back arrow leading a bar and `MoreVert` opening its menu, in
  hammer-editor (`.../storyeditor/scenelist/SceneListUi.kt` and most of its screens), tivi
  (`ui/show/details/.../ShowDetails.kt`) and the cmp-examples (`codeviewer/.../CodeViewerView.kt`,
  `nav_cupcake/.../CupcakeScreen.kt`, `issues/.../JetIssuesView.kt`).
- **A search field's leading icon**: tivi's shared search field leads with `Search`
  (`common/ui/compose/.../SearchTextField.kt`). No corpus
  puts a clear icon at a field's end; the gallery's is its own choice.
- **The extended set**: 61 more names, reached in 37 files, mostly in hammer-editor, such as
  `Visibility`, `VisibilityOff`, `VideoLibrary`, `Weekend`, `Code`, `Sort`, `Launch`,
  `TextSnippet` and `CalendarToday`, are in the opt-in `compose-raven-material-icons-extended`
  ([Material Icons: the extended module](issues/archive/0517-material-icons-the-extended-module.md)).
- **An app's own icons in the same namespace**: tivi's `Icons.AutoMirrored.Filled.ArrowBackForPlatform`
  is an extension property of its own, which the yardstick doesn't count as missing.

What a sample shows (`samples/icons` does):

- every core icon in a lazy grid, the AutoMirrored ones first
- a search field with a leading search icon and a clear icon, matching the Kotlin name or the file
  stem
- a choice of the five styles and of five sizes (18 to 96 dp)
- right to left, which flips only the AutoMirrored icons
- icons tinted, following a surface's content colour, and in an enabled and a disabled button
- `Image(Icons.Filled.Star)` drawing black, its own colour

## LocalContentColor

[Drawing and colour: LocalContentColor](issues/archive/0451-drawing-and-colour-localcontentcolor.md):
the content colour, readable everywhere and colouring `Text` and `Icon` where provided.

How the corpora use it (about 3.5% of files):

- **Secondary text and icons**: the content colour read and faded, `copy(alpha = 0.6f)` most often
  (0.3 to 0.7 elsewhere), for captions, hints and inactive icons that should follow whatever colour
  their container gives.
- **An icon matching its container**: an `Icon` tinted with the content colour read explicitly,
  inside buttons, chips and bars that set it.
- **A custom container providing it**: a component of the app's own that provides its content
  colour to what it holds, as Material's containers do (cmp-examples and tivi).

What an original sample should show: a card of the app's own that provides a content colour to
its title, caption and icon, the caption a faded copy of it; the same card in a disabled state
inside a button, fading as Raven fades it; and an icon beside a label that changes with them.

## RoundedCornerShape's forms

[Drawing and colour: RoundedCornerShape's forms](issues/archive/0453-drawing-and-colour-roundedcornershape-forms.md):
`RoundedCornerShape(percent)`, its per-corner percentages and `size`, and `CircleShape` as 50%.

How the corpora use them (7 files, all kotlinconf-app): pills and rounded badges given a
percentage so they stay rounded whatever their length (`RoundedCornerShape(percent = …)`), a shape
rounded on one side only by per-corner percentages (top end and bottom end), and a few sizes given
as a plain length (`size = …`).

What an original sample should show: a pill whose label changes length and stays a pill, a tab
rounded on its end side only, and a card that grows when expanded, its percentage corners growing
with it.

## Path and Brush

[Drawing and colour: Path and Brush](issues/archive/0452-drawing-and-colour-path-and-brush.md):
`Path`, `drawPath`, `SolidColor` and the linear gradients, brush draws, and `background(brush)`.

How the corpora use them:

- **Charts and diagrams drawn by hand**: hammer-editor draws a donut chart, a timeline and
  illustrations with paths and arcs (`composeUi/.../HdDonutChart.kt`, `TimelinePainter.kt`,
  `IntroIllustrations.kt`); cmp-examples' map view draws over its tiles (`imageviewer/mapview-desktop/.../MapView.kt`).
- **Small glyphs**: status glyphs and markers drawn as paths beside text (hammer-editor's
  `HdStatusGlyph.kt`, its encyclopedia entries).
- **Gradient scrims and fades**: tivi's gradient scrim over images and its home screen's fade
  (`common/ui/compose/.../GradientScrim.kt`, `ui/root/.../Home.kt`), a vertical gradient most
  often, from a colour to transparent.
- **Decorative gradients**: kotlinconf-app's feedback form and party animation, and its colour
  values (`app/ui-components/.../FeedbackForm.kt`, `PartyAnimation.kt`, `ColorValues.kt`);
  hammer-editor's markdown cards.

What an original sample should show: a donut or pie chart drawn with arcs and its legend's
glyphs drawn as paths, a picture with a gradient scrim fading to transparent under its caption, a
stroked path with round caps and joins, and a card whose background is a gradient in a rounded
shape, its padding inside the gradient.

## Rounded clipping: clip(shape) and Surface

[Rounded clipping: clip(shape) and Surface](issues/archive/0485-rounded-clipping-clip-and-surface.md),
on Raven's rounded clip ([Raven: rounded clipping](issues/archive/0483-raven-rounded-clipping.md)):
`Modifier.clip(RoundedCornerShape | CircleShape)` cutting what follows it, `Surface(shape)`
cutting its content, and start and end corners mirrored under right-to-left.

How the corpora use it (63 files: kotlinconf-app 32, compose-multiplatform 17, hammer-editor 8,
tivi 6):
- **A clip, then a fill**: the commonest chain is a `clip` with a `background` on the next line,
  then a `clickable` or a `border`. The fill takes the clip's corners, and so does the press
  highlight.
- **Theme shapes**: kotlinconf-app clips cards, filter chips, menu rows, search bars and
  navigation items with its theme's two rounded shapes (8 dp and 16 dp), 30 times; others use
  `MaterialTheme.shapes`.
- **Circles** (23 uses): round icon buttons, an overlay button on a picture, avatars and gallery
  thumbnails (a `Box` or an `Image` clipped to `CircleShape`), and the thumb of a toggle.
- **Pills by percentage**: a toggle's track and a segmented switcher's items, clipped to 50% or
  100% corners.
- **Charts**: bars clipped to a 2 dp rounded rectangle, and a donut chart clipped to a circle.
- **Shapes of their own**: a triangle edge and a few other `Shape` implementations, which
  compose-raven doesn't take.

What an original sample should show:
- a card whose coloured header fills its top edge and is cut by the card's corners;
- a round avatar cropped from a square picture;
- a circular icon button whose press highlight stays round;
- a pill toggle whose thumb is a circle;
- a list row that turns over to right-to-left, its one rounded side moving with it;
- a `Surface` with a picture filling it edge to edge, cut at its corners.

## Arrangements, flow lines, fractions and loose weights

[Layout: arrangements, fractions and weights](issues/archive/0456-layout-arrangements-fractions-and-weights.md),
on Raven's justify, line spacing and slot sizes
([Raven: justify, line spacing and slot sizes](issues/archive/0454-raven-justify-line-spacing-and-slot-sizes.md)):
every `Arrangement`, `FlowRow`'s `verticalArrangement` and `itemVerticalAlignment`,
`fillMax*(fraction)`, `weight(fill = false)` and `matchParentSize`.

How the corpora use them:
- **Arrangements**:
  - `SpaceBetween` (22 uses), `Center` (20), `End` (14) and `SpaceEvenly` (4), in 47 files, most
    in hammer-editor (32).
  - `SpaceBetween` is nearly always on a `Row`: a title at one end, actions at the other.
  - `spacedBy` with an alignment is in 26 files, mostly hammer-editor's: a group of buttons kept
    together at the end of a bar.
- **`FlowRow`** (33 files, hammer-editor 27): filter and tag chips, active-filter strips, chip
  inputs that wrap, entry grids, and the buttons of a confirmation dialog wrapping on a narrow
  window. 26 of its 43 calls give a `verticalArrangement` for the gap between lines.
- **Loose weights** (`fill = false`, 26 files, mostly hammer-editor): mostly a `Column` sharing a
  row's width without being stretched to it, so a short one stays short and what follows sits
  right after it.
- **Fractions** (17 files): three dialogs and a long list 90% of the window's height; a search
  field, a title or a zoom control a fixed share (20% to 50%) of the width.
- **`matchParentSize`** (11 files): something drawn behind or over a `Box`'s content at exactly
  its size, never making it larger: a background or gradient `Box`, a `Spacer` used as a scrim, an
  image behind, a canvas over.

What an original sample should show:
- a toolbar whose title is at the start and whose actions are grouped at the end
  (`SpaceBetween`, and `spacedBy(…, Alignment.End)`);
- a tag strip that wraps onto more lines as the window narrows, with a gap between lines that
  differs from the gap between tags;
- a dialog 90% of the window's height;
- a row whose label column takes at most half the row but stays as short as its text;
- a card with a gradient scrim behind its text that exactly matches the card's size, wherever its
  content makes it.

## Size layers: aspectRatio and wrapContent

[Layout: size layers](issues/archive/0457-layout-size-layers.md), with Raven's SizeBox sized by its
ratio (spec section 11, change 49): `aspectRatio` sizing the rest of the chain to a ratio, and
`wrapContentSize`, `wrapContentWidth` and `wrapContentHeight` letting content be its own size
inside the room the chain before gives.

How the corpora use them:
- **`aspectRatio`** (19 files, its 31 calls mostly constant ratios):
  - Square thumbnails and tiles (`1f`, 12 uses).
  - Poster-shaped cards at 2:3 (7 uses, the shape of a show's or a film's artwork, in tivi's grids
    and carousels).
  - Wide cover images at 16:11 (5 uses, also tivi's).
  - A few 4:3 and near-square ones.
  - Most often on a `Card` or `Box` holding an image, in grids and carousels whose column or row
    decides the width, so the height follows.
- **`wrapContent*`** (15 files, 19 calls):
  - `wrapContentHeight()`, sometimes aligned to the centre, on rows and text that would otherwise
    stretch to their parent's height.
  - `wrapContentSize(Alignment.Center)` to centre a loading indicator or an error message in all
    the room.
  - `wrapContentWidth(Alignment.End)` to push something to the end of a filled row.
  - `unbounded = true` (4 calls), letting a menu or an overflowing image be larger than its room.
    compose-raven takes it but can't honour it.

What an original sample should show:
- a grid of square thumbnails whose size follows the window's width;
- a horizontal carousel of poster cards at 2:3 under a wide 16:11 header image;
- a loading spinner centred in the whole screen with `fillMaxSize().wrapContentSize()`;
- a filled row whose last item is pushed to the end with `wrapContentWidth(Alignment.End)`.

## Scroll layers and scrollbars

[Scrolling: scroll layers and scrollbars](issues/archive/0458-scrolling-scroll-layers-and-scrollbars.md):
`Modifier.verticalScroll` and `horizontalScroll` as scroll layers, and Compose for Desktop's
scrollbar API (`VerticalScrollbar`, `HorizontalScrollbar`, `rememberScrollbarAdapter`,
`ScrollbarStyle`) drawing nothing beside Raven's own bars.

How the corpora use them:
- **`verticalScroll`** in 63 files, mostly hammer-editor's (44):
  - Nearly always on a `Column` (or a `Box`) that holds a settings page, a detail screen, a form
    or a dialog's body taller than the window.
- **`horizontalScroll`** (9 files): a strip of chips or buttons wider than its row.
- **Scrollbars** (18 files, nearly all compose-multiplatform's desktop examples):
  - A code editor, a file tree, an issue list and an image gallery each put a `VerticalScrollbar`
    beside their scrolling content, in a `Box`, aligned to its end edge.
  - Its adapter is made from the same state as the list, or the `verticalScroll` beside it.
  - A few have their own wrapper (`ScrollableColumn`) that pairs the two.

What an original sample should show:
- a long settings page in a `Column` with `verticalScroll`, padded inside the scroll so the
  padding scrolls away;
- a chip strip with `horizontalScroll`;
- a file list in a `Box` with a `VerticalScrollbar` beside it, as desktop code writes it, which
  compose-raven shows with Raven's own bar, once.

## Content padding, fillParentMax and scroll state

[Scrolling: content padding and scroll state](issues/archive/0459-scrolling-content-padding-and-scroll-state.md):
`contentPadding` on the lazy lists and grids, `LazyItemScope`'s `fillParentMax*`, and the scroll
states' `maxValue`, `viewportSize`, `canScrollForward`, `canScrollBackward`,
`isScrollInProgress`, `scrollBy` and `animateScrollBy` as `ScrollableState`.

How the corpora use them:
- **`contentPadding`** on a lazy list or grid in 39 files (hammer-editor 21, tivi 11):
  - Most often passed down from the screen's own `contentPadding` parameter, so the list scrolls
    under a top bar or a bottom bar and still starts and ends clear of it.
  - Otherwise a fixed padding, often vertical only, so the first and last items sit away from the
    edges without a gap that stays when scrolled.
  - A few use the bottom inset.
- **`fillParentMax*`** (3 files, tivi's): a season row as wide as the list, and a poster at a fifth
  of the list's width in a horizontal row (alongside `aspectRatio(2 / 3f)`).
- **Scroll state**:
  - `scrollBy` (21 uses), mostly to scroll by a step from keys or buttons.
  - `canScrollForward` and `isScrollInProgress` (8 each), to show or hide an arrow, a shadow or a
    button while there is more to scroll or while scrolling, read in `if` blocks, a
    `LaunchedEffect` or a `snapshotFlow`.
  - `maxValue` (7), to tell when a scroll has reached its end.

What an original sample should show:
- a screen whose list scrolls under a translucent top bar, its `contentPadding` keeping the first
  item clear of the bar at rest;
- a horizontal row of posters each a fifth of the row's width;
- "more below" and "back to top" controls that appear from `canScrollForward` and
  `canScrollBackward`, and a header that hides while `isScrollInProgress`;
- keyboard paging with `scrollBy`.

## Text: maxLines, AnnotatedString and em

[Text: maxLines, AnnotatedString and em](issues/archive/0462-text-maxlines-annotatedstring-and-em.md),
on Raven's line limits and styled spans
([Raven: line limits, styled spans and an input's selection](issues/archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md)):
`Text(maxLines, overflow)`, `AnnotatedString` with `buildAnnotatedString`, `SpanStyle`,
`TextDecoration` and `LinkAnnotation`, and `em`.

How the corpora use them:
- **`maxLines`** in 91 files:
  - Overwhelmingly `maxLines = 1` with `TextOverflow.Ellipsis` (70 uses): titles, names, file paths
    and labels in list rows and cards, cut short with "…".
  - `maxLines = 2` or `3` for a card's description or a summary under its title.
- **`buildAnnotatedString`** in 15 files:
  - A code editor colouring its text range by range (`addStyle`, most of the corpora's 98 uses), a
    diff marking conflicting lines, and Markdown-like styling of a note.
  - A talk card or a search result with the matched words highlighted (`withStyle`).
  - An about screen, licence screens and a settings page with inline links (`LinkAnnotation.Url`,
    `withLink`), and a linkify helper turning addresses in text into links.
- **`SpanStyle`** mostly sets a colour, then a weight, a size, a background or a decoration.
- **`em`** appears almost only in Compose for Web's CSS tests, not in app text.

What an original sample should show:
- a list of items whose long titles are cut to one line with "…", and descriptions cut to two;
- a search screen highlighting the matched words of each result in a bold, coloured background;
- an about screen with a sentence holding two links, one opening a web page and one handled by the
  app;
- a small code view colouring keywords, strings and comments with `addStyle`.

## Text fields: TextFieldValue, TextFieldState and BasicTextField

[Text fields: TextFieldValue, TextFieldState and BasicTextField](issues/archive/0463-text-fields-textfieldvalue-textfieldstate-and-basictextfield.md),
on Raven's input selection
([Raven: line limits, styled spans and an input's selection](issues/archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md)):
`TextFieldValue` and `TextRange`, `TextFieldState` with `rememberTextFieldState`, `edit { }` and
`clearText`, and `BasicTextField` with its `decorationBox`.

How the corpora use them:
- **`rememberTextFieldState`** (9 files, mostly kotlinconf-app):
  - Search fields in a header, a large search bar, the schedule and speakers screens, read for
    filtering as the user types.
  - A feedback form's comment, and a licence screen's filter.
- **`clearText`** (12 files): a clear or close button beside a search field empties it.
- **`BasicTextField`** (10 files, mostly hammer-editor):
  - Fields with a look of their own: a hairline-underlined field, a search field, and a chip
    input whose chips sit in the decoration before the text.
  - A feedback form, and the editor's dropdowns.
- **`TextFieldValue`** (3 files, tivi's): its search, keeping the caret while the app updates the
  query.

What an original sample should show:
- a search header whose field filters a list as the user types, with a clear button calling
  `clearText()`;
- a field drawn as a single underline with a leading label in its `decorationBox`;
- a field that rewrites what is typed (uppercase codes, or a formatted number) without moving the
  caret.

## Interaction sources and indication

[Interaction: sources and indication](issues/archive/0467-interaction-sources-and-indication.md):
`MutableInteractionSource` and its interactions, `collectIsHoveredAsState`,
`collectIsPressedAsState` and `collectIsFocusedAsState`, `hoverable`, `interactionSource` on
`clickable`, `focusable`, `draggable` and the controls, `Indication` with `LocalIndication`, and
`clickable(role)`.

How the corpora use them:
- **`MutableInteractionSource`** in 22 files across all four corpora. Most often it is made only
  to pass to `clickable` with `indication = null` (18 uses), for a clickable area that draws its
  own state or none.
- **Collected states** shape a composable by its interaction:
  - A file tree's rows, an interactive row and a resize handle change their colour or background
    with hover, often animated (`animateColorAsState`).
  - A large search bar reacts to its field's focus.
- **`indication = LocalIndication.current`** (4 uses): a clickable keeping the default while
  passing its own source.
- **`clickable(role = …)`**: `Button` (14), `Tab` (8), `Switch` (5), `RadioButton` and `Checkbox`
  (3 each), on custom-drawn controls whose accessible role must say what they are.

What an original sample should show:
- a file tree whose rows tint under the pointer from `collectIsHoveredAsState`, with the tint
  animated;
- a draggable split handle that highlights while hovered and while dragged;
- a custom tab strip of clickable boxes with `role = Role.Tab` and the default hover and press
  shade;
- a card clickable with `indication = null` that shows its own pressed scale instead.

## Selectable, toggleable and semantics

[Interaction: selectable, toggleable and semantics](issues/archive/0468-interaction-selectable-toggleable-and-semantics.md):
`selectable`, `toggleable`, `triStateToggleable` and `selectableGroup`, and the semantics
`selected`, `stateDescription`, `liveRegion`, `clearAndSetSemantics` and
`semantics(mergeDescendants = true)`.

How the corpora use them:
- **`selectable`** (10 files) and **`toggleable`** (9) make custom controls out of a row or a
  box. The roles given are `Tab` (5), `Switch` (4), `RadioButton` and `Checkbox` (3 each).
  `triStateToggleable` is in none.
- **`selectableGroup()`** (7 files) wraps a set of `selectable` items, as in two switchers and a
  settings screen's choices.
- **`liveRegion = LiveRegionMode.Assertive`** (4 files) is on the text that changes after a load:
  an error message, and the empty or loading states of the schedule and speakers screens.
- **`mergeDescendants = true`** and **`clearAndSetSemantics`** (4 files each) set a
  `contentDescription`, a role or `heading()` for a row of an icon and texts.
- **`stateDescription`** is in 4 files.

What an original sample should show:
- a segmented switcher of `selectable` boxes with `role = Role.Tab` in a `selectableGroup`;
- a settings list whose rows are `toggleable` with `role = Role.Switch`, each merged so it reads
  as one name;
- a "select all" box built with `triStateToggleable`;
- a status line that is a live region, announcing "Loading" and then the result.

## Moving focus and focus properties

[Focus: moveFocus and focusProperties](issues/archive/0469-focus-movefocus-and-focusproperties.md):
`FocusManager.moveFocus(FocusDirection)` and `focusProperties { canFocus }`.

How the corpora use them:
- **`focusProperties { canFocus = false }`**: in 3 of the 4 files.
  - On a custom toggle inside a settings row, so the row, not the toggle, takes the keyboard.
    The toggle's semantics are also cleared there.
  - On a tag chip in a tag field, so Tab goes on to the field.
  - Switched on and off with a pane's state, on a pane container.
- **`next` and `previous`**: in the fourth file, a benchmark, which chains two fields with
  `focusProperties { next = … }` and `{ previous = … }`. Raven ignores them (section 12).
- **`moveFocus(FocusDirection.Next | Previous)`**: one file, which moves the focus from a key
  handler on Tab and Shift+Tab.

What an original sample should show:
- a settings row that takes the focus while its toggle can't;
- a form whose fields move on with `moveFocus(FocusDirection.Next)` when a field is filled in;
- a tag field whose chips Tab skips.

## Keyboard options and IME actions

[Text fields: KeyboardOptions and IME actions](issues/archive/0464-text-fields-keyboardoptions-and-ime-actions.md):
`KeyboardOptions`, `KeyboardType`, `ImeAction`, `KeyboardCapitalization` and the full
`KeyboardActions`.

How the corpora use them:
- **`imeAction`**: `Done` (19 uses), `Default` (3), `Search` and `Next` (1 each).
- **Callbacks**: `onDone` (18) and `onSearch` (8) are most of them; `onGo`, `onNext`,
  `onPrevious` and `onSend` appear once each.
- **`keyboardType`**: `Number` (5), `Email` (2), and `Uri`, `Phone`, `Password` and `Ascii` (1
  each).
- **`capitalization`**: `None` (24) to stop names and codes being capitalized; `Words` (6) for
  titles.

What an original sample should show:
- a search box whose Enter runs `onSearch`;
- a sign-up form: an email field with `KeyboardType.Email`, a password field with
  `KeyboardType.Password`, and each field's `ImeAction.Next` moving on to the next, the last one
  `Done`;
- a number field with `KeyboardType.Number`.

## Dividers and clickable surfaces

[Dividers and Surface: thickness and clickable surfaces](issues/archive/0491-dividers-and-surface-thickness-and-clickable-surfaces.md):
`HorizontalDivider(thickness)`, `VerticalDivider(thickness)`, `DividerDefaults`, and
`Surface(onClick)`, `Surface(selected, onClick)` and `Surface(checked, onCheckedChange)`.

How the corpora use them:
- **Divider thickness**: `Dp.Hairline` (99 uses), `1.dp` (22) and `2.dp` (6). Mostly the
  thinnest line between list rows and panes, with a heavier one under a header.
- **`Surface(onClick = …)`**: 2 files, a date-time field and a library surface. Neither corpus
  uses the `selected` or `checked` forms. `tonalElevation` is given 4 times (0 to 4 dp).

What an original sample should show:
- a list of rows parted by hairline dividers, with a 2-unit divider under its header;
- a grid of rounded cards, each a `Surface(onClick)` whose hover shade follows its corners;
- a filter bar of `Surface(selected, onClick)` chips;
- a `Surface(checked, onCheckedChange)` setting tile.

## Animated content

[Animation: AnimatedContent and Crossfade](issues/archive/0470-animation-animatedcontent-and-crossfade.md):
`AnimatedContent`, `ContentTransform`, `togetherWith`, `using`, `SizeTransform`, the slide
helpers, and `Crossfade`.

How the corpora use them:
- **`AnimatedContent`**: 18 files. Most swap one state's view for another, such as a loading,
  error or loaded screen, a navigation rail's expanded or collapsed header, or a button's label.
- **`togetherWith`**: 11 of the calls, with a `fadeIn` on the enter side.
- **`using`**: 4 of the calls. Every `SizeTransform` given (3) is `SizeTransform(clip = false)`,
  for content that grows past its old bounds.
- **`contentKey`**: 3 uses, keeping a screen when only its data changes.
- **`slideIntoContainer`**: once, for a pager-like change.
- **`Crossfade`**: 7 files, swapping small states:
  - a navigation item's icon when selected;
  - a refresh button's icon for a spinner;
  - a scrim;
  - an intro gate;
  - a chart's tooltip for the hovered slice.

What an original sample should show:
- a counter whose digits slide up or down by the direction of the change, using
  `slideIntoContainer` and `slideOutOfContainer` chosen from `initialState` and `targetState`;
- a card whose collapsed and expanded forms swap with `AnimatedContent`, its size animated by the
  default `SizeTransform`;
- a status area that goes from loading to loaded to error, keyed by `contentKey`;
- a refresh button that crossfades its icon to a spinner while refreshing.

## Animated content size

[Animation: animateContentSize](issues/archive/0471-animation-animatecontentsize.md):
`Modifier.animateContentSize(animationSpec, alignment, finishedListener)`.

How the corpora use it (7 calls in 6 files):
- **Arguments**:
  - 3 calls take none;
  - 2 take only a `spring` (one bouncy, `DampingRatioLowBouncy` with `StiffnessLow`);
  - 2, in a feedback form, take `alignment = Alignment.Center` and a stiff spring.
- **What changes size**:
  - a summary whose `maxLines` grows when clicked;
  - a sort chip's label;
  - an error-or-loading column;
  - a navigation rail's column;
  - an image viewer's rounded panel.

What an original sample should show:
- a description that expands from three lines to all of them on a click, the list below moving
  with it;
- a chip whose label changes length;
- a centred row of choices that grows as one opens, with `alignment = Alignment.Center`.

## Sizes and positions

[Measuring: onSizeChanged and onGloballyPositioned](issues/archive/0473-measuring-onsizechanged-and-ongloballypositioned.md):
`onSizeChanged`, `onGloballyPositioned`, `LayoutCoordinates` and its positions and bounds.

How the corpora use them:
- **`onSizeChanged`** (7 files) keeps a measured size in state for later layout:
  - a title bar's height, converted with `toDp`;
  - a dropdown row's height;
  - a bottom bar's width;
  - a strip and a footer that scroll away by their own height;
  - a scaffold;
  - a falling-balls demo's area.
- **`onGloballyPositioned`** (3 files) records where things are, for something drawn over them
  later: a scene tree's rows and list, a coach mark's target, a position readout.

What an original sample should show:
- a footer that hides as the list scrolls, by its measured height;
- a coach-mark overlay that points at a button found with `onGloballyPositioned` and
  `boundsInRoot()`.

## Layout modifiers and intrinsic sizes

[Measuring: Modifier.layout and IntrinsicSize](issues/archive/0474-measuring-modifier-layout-and-intrinsicsize.md):
`Modifier.layout` and `IntrinsicSize`.

How the corpora use them:
- **`Modifier.layout`** (3 files), each laying out at `constraints.maxWidth`:
  - a modifier that drops the width constraint for its content;
  - a tab indicator placed under the selected tab;
  - a party animation placing fixed-size images at fractions of its area.
- **`IntrinsicSize`** (12 calls in 11 files):
  - `height(IntrinsicSize.Min)` (7): rows whose divider (2) or `fillMaxHeight` box (3) spans the
    height of their tallest item, in a dialog, a grid, a chapter list, a log and a plugin list,
    and in a card and a timeline rail;
  - `width(IntrinsicSize.Min)` (3), in an editor's top bar;
  - `width(IntrinsicSize.Max)` (2): a split button and a segmented picker whose parts match the
    widest.

What an original sample should show:
- a list of cards, each a `Row(Modifier.height(IntrinsicSize.Min))` with a coloured rail that
  fills the card's height beside text of varying length;
- a segmented picker with `width(IntrinsicSize.Max)` whose segments all take the widest one's width;
- a tab row whose indicator slides under the selected tab, placed with `Modifier.layout`.

## Dark theme, windows and dialogs

[Platform shims: dark theme, windows and dialogs](issues/archive/0477-platform-shims-dark-theme-windows-and-dialogs.md):
`isSystemInDarkTheme`, `LocalSystemTheme`, the `WindowState` overloads,
`singleWindowApplication(icon)` and `DialogProperties`.

How the corpora use them:
- **`isSystemInDarkTheme()`** (9 files) chooses the app's colours, as in
  `if (isSystemInDarkTheme()) darkColors() else lightColors()`, or a theme's dark or light form.
- **`DialogProperties`**:
  - `usePlatformDefaultWidth = false` (6 uses), for dialogs that size themselves;
  - `dismissOnClickOutside = false` (once), for a dialog that must be answered.
- **`WindowPlacement.Fullscreen`** is in one file.

What an original sample should show:
- an app whose theme follows the desktop's dark mode live, through
  `RavenTheme(dark = isSystemInDarkTheme())`;
- a confirmation dialog that a click outside dismisses, beside one with
  `dismissOnClickOutside = false` that must be answered;
- a window opened with `rememberWindowState(width = …, height = …)`.

## Strings, clipboard and keyboard

[Platform shims: strings, clipboard and keyboard](issues/archive/0478-platform-shims-strings-clipboard-and-keyboard.md):
`getString`, `getPluralString`, `Clipboard`, `ClipEntry` and `LocalSoftwareKeyboardController`.

How the corpora use them:
- **`getString` outside composition** (imported in 14 files), mostly in services and their tests:
  notification texts, a jump list, a conference service and UI tests that compare a screen's text
  with its string. A few pass a `ResourceEnvironment` first (`getString(environment, res)`), which
  compose-raven doesn't offer: the current language is the environment.
- **`LocalClipboard`** with `setClipEntry(…)` of a plain-text entry copies the app's version
  string and other values.
- **`LocalSoftwareKeyboardController.current?.hide()`** (once) closes the software keyboard, which
  does nothing on the desktop.

What an original sample should show:
- a "copy link" button using `LocalClipboard` and `ClipEntry.withPlainText`;
- a notification or status message whose text comes from `getString` in a coroutine, in the
  current language;
- a search field that hides the software keyboard on submit, harmless on the desktop.

## Rotation

[Rotation: images, icons and DrawScope](issues/archive/0482-rotation-images-icons-and-drawscope.md):
`Modifier.rotate`, `graphicsLayer { rotationZ }`, and `DrawScope.rotate`, `translate` and
`withTransform`.

How the corpora use them:
- **`Modifier.rotate`** (7 files) is mostly on a `Box` or a `Text`, and once each on an `Icon` and
  an `Image`, by the composable nearest each call:
  - a chapter's expand chevron (`Icon`);
  - a rotated label;
  - a loading indicator;
  - decorative shapes in a greeting card;
  - diamond markers (45°) on a timeline;
  - turning words.

  compose-raven turns only the `Icon` and the `Image`.
- **`rotationZ`** in `graphicsLayer`: 6 uses; `rotationY` once, which isn't offered.
- **`DrawScope.rotate`** and **`translate`** (2 files each) and **`withTransform`** (1) draw turned
  marks in a `Canvas`.

What an original sample should show:
- a collapsible section whose `Icon` chevron turns on `animateFloatAsState`;
- a refresh button whose icon spins on an infinite transition while it loads;
- a `Canvas` gauge whose needle and tick labels are drawn under `rotate`.

## Drawing around the content

[Drawing: drawWithContent and drawWithCache](issues/archive/0492-drawing-drawwithcontent-and-drawwithcache.md):
`drawWithContent`, `ContentDrawScope`, `drawWithCache`, `onDrawBehind` and `onDrawWithContent`.

How the corpora use them:
- **`drawWithContent`** (5 files):
  - a gradient scrim over content;
  - a tabbed page's accent bar drawn over the selected tab;
  - a text field's border lines drawn over the field;
  - two that go further: an image scaled through `drawIntoCanvas`, and a theme change recorded into
    a `GraphicsLayer`. Neither of those is offered.
- **`drawWithCache`** (9 files) keeps a gradient or a path between frames:
  - `onDrawBehind` (7): a donut chart, a scroll bar, empty-state and intro illustrations, an image
    drop zone, a project card, a timeline;
  - `onDrawWithContent` (2): borders drawn over their content.

What an original sample should show:
- a list whose bottom fades under a gradient scrim drawn over it with `drawWithContent`;
- an avatar with an unread badge drawn over its corner;
- a donut chart whose arcs and gradient are built once in `drawWithCache` and rebuilt on resize.

## Previewing keys

[Keys: onPreviewKeyEvent](issues/archive/0495-keys-onpreviewkeyevent.md):
`Modifier.onPreviewKeyEvent` and `Window(onPreviewKeyEvent)`.

How the corpora use them (one editor app and its tests for most of them):
- **Escape routed by focus** (`EscapeRouter`, `EscapeToPane`, an escape ladder): Escape closes the
  innermost thing open before a field or a list takes it.
- **Window chords and a double-Shift palette**: shortcuts that must beat a text field.
- **Keys a field or list would otherwise take**: Enter, Backspace and the arrows in a chip input,
  a dropdown and a searchable list dialog.
- **`Window(onPreviewKeyEvent = …)`** on two windows.

What an original sample should show:
- a search dialog whose list moves with the arrow keys while the field keeps the focus, previewing
  Up and Down before the field;
- a chip input whose Backspace on an empty field removes the last chip;
- an app-wide shortcut on the `Window` that works even while a text field has the focus.

## Tooltips

[Tooltips: TooltipArea and BasicTooltipBox](issues/archive/0496-tooltips-tooltiparea-and-basictooltipbox.md):
`TooltipArea`, `TooltipPlacement`, `BasicTooltipBox` and `rememberBasicTooltipState`.

How the corpora use them (3 files):
- **`TooltipArea`**: one desktop file, with a composable tooltip of its own.
- **`BasicTooltipBox`**: a header's toggle button and a top menu button, each with
  `rememberBasicTooltipState`.

What an original sample should show:
- a toolbar whose icon buttons show a composable tooltip (an icon, a label and a shortcut) after
  half a second's hover with `TooltipArea`;
- a toggle button with a `BasicTooltipBox` hint placed below it.
