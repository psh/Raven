---
status: closed
---

# Window insets: zero on the desktop

Build Compose's insets API with every system inset zero, as [Window insets](../../spec.md#window-insets-compose-parity) designs it and as desktop Compose behaves, so common code that pads by `safeDrawing` or `statusBars` compiles and lays out as on the desktop. The yardstick finds `WindowInsets` in 3.7% of files, in all four corpora, `windowInsetsPadding` 1.9%, `safeDrawing` 1.7%, `asPaddingValues` 0.7%. Pure Kotlin. From [Compose parity: a zero-insets WindowInsets](0442-compose-parity-a-zero-insets-windowinsets.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `WindowInsets` and `WindowInsets(left, top, right, bottom)` (in `Dp` and in pixels), the system insets (`safeDrawing`, `safeContent`, `safeGestures`, `systemBars`, `statusBars`, `navigationBars`, `ime`, `displayCutout`, `captionBar`, `tappableElement`, `waterfall`) all zero, `WindowInsetsSides`, `only`, `add`, `union`, `exclude`, `asPaddingValues`, in Compose's package.
- [x] `Modifier.windowInsetsPadding`, `safeDrawingPadding`, `safeContentPadding`, `systemBarsPadding`, `statusBarsPadding`, `navigationBarsPadding`, `imePadding`, `consumeWindowInsets`, and `windowInsetsTopHeight`/`BottomHeight`/`StartWidth`/`EndWidth`, padding or sizing by the insets (start and end following right-to-left).
- [x] Tests: an app's own insets padding a box, `only` and `add`, consumption keeping a nested padding from doubling, the system insets adding nothing. *Except* consumption: compose-raven has no modifier locals for an outer padding to tell the inner one, so `consumeWindowInsets` is accepted and does nothing (section 12 has the row).
- [x] Spec section 12: a row for the system insets always being zero, as on desktop Compose.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use it (a corpus file padding by `safeDrawing`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

Built on 2026-12-10 in `raven.compose.foundation.layout`'s `WindowInsets.kt`: the interface in
pixels, `WindowInsets(…)` in `Dp` and in pixels, the system insets as extensions on its companion
(all zero), `WindowInsetsSides` (start and end following the direction, left and right not),
`only`, `add`, `union`, `exclude`, `asPaddingValues` (composable, or given a density and a
direction), `windowInsetsPadding` and the six named paddings, `consumeWindowInsets` (accepted), and
the four `windowInsets*Height`/`Width` modifiers. `WindowInsetsTest` (3). The yardstick's rerun no
longer finds the insets' names; it still lists `WindowInsets.safeDrawing` and the others as missing
*members*, as its index doesn't see extensions on a companion, but code using them compiles (the
test does). `WindowInsets.none` is the apps' own; `MutableWindowInsets` (0.2%) is left.
