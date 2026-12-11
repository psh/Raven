---
status: open
---

# Window insets: zero on the desktop

Build Compose's insets API with every system inset zero, as [Window insets](../spec.md#window-insets-compose-parity) designs it and as desktop Compose behaves, so common code that pads by `safeDrawing` or `statusBars` compiles and lays out as on the desktop. The yardstick finds `WindowInsets` in 3.7% of files, in all four corpora, `windowInsetsPadding` 1.9%, `safeDrawing` 1.7%, `asPaddingValues` 0.7%. Pure Kotlin. From [Compose parity: a zero-insets WindowInsets](archive/0442-compose-parity-a-zero-insets-windowinsets.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `WindowInsets` and `WindowInsets(left, top, right, bottom)` (in `Dp` and in pixels), the system insets (`safeDrawing`, `safeContent`, `safeGestures`, `systemBars`, `statusBars`, `navigationBars`, `ime`, `displayCutout`, `captionBar`, `tappableElement`, `waterfall`) all zero, `WindowInsetsSides`, `only`, `add`, `union`, `exclude`, `asPaddingValues`, in Compose's package.
- [ ] `Modifier.windowInsetsPadding`, `safeDrawingPadding`, `safeContentPadding`, `systemBarsPadding`, `statusBarsPadding`, `navigationBarsPadding`, `imePadding`, `consumeWindowInsets`, and `windowInsetsTopHeight`/`BottomHeight`/`StartWidth`/`EndWidth`, padding or sizing by the insets (start and end following right-to-left).
- [ ] Tests: an app's own insets padding a box, `only` and `add`, consumption keeping a nested padding from doubling, the system insets adding nothing.
- [ ] Spec section 12: a row for the system insets always being zero, as on desktop Compose.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use it (a corpus file padding by `safeDrawing`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
