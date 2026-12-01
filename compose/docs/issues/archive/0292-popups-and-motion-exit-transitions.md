---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Popups and motion: exit transitions

## Question

How `AnimatedVisibility` gets exit transitions (`fadeOut`, `slideOut*`, `scaleOut`, `shrinkOut`): a Raven change for exit animations (fly, scale, slide out) that keeps a removed widget drawn until its animation ends, or compose-raven keeping the node alive and animating it itself. What happens to a widget removed mid-animation, and what proves it. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **Fork change: a render transform.** `Rwidget_set_render_transform(Rid widget, float translate_x, float translate_y, float scale_x, float scale_y, float origin_x, float origin_y)` moves and scales what a widget and its children draw, but not its layout or hit-testing, as Raven's transitions do. Raven gains no exit transitions and no ghosts for widgets: the content's life stays in Kotlin.
- **`AnimatedVisibility`, enter and exit**: both run on compose-raven's own animations (`Animatable`, `spring`, `tween`, on the frame clock) over the render transform and `Rwidget_set_opacity`, with their specs honoured. That ends "Enter specs map to the nearest Raven transition" and "Exit supports `fadeOut()` only". `Modifier.appearTransition` and `TransitionRequester` stay as Raven's own transitions, for Raven's look. While it exits, the content stays composed and laid out, and it is removed when the exit ends, as in Compose.
- **The transitions**: `fadeIn`/`fadeOut`; `slideIn`/`slideOut` and their horizontal and vertical variants; `scaleIn`/`scaleOut` with `transformOrigin`; and `expandIn`/`shrinkOut` and their horizontal and vertical variants, which animate the laid-out size (set every frame, with clipping on), so siblings move with it. They combine with `+`, and `EnterTransition.None` and `ExitTransition.None` exist. Specs come from compose-raven's `spring` and `tween`, with Compose's defaults. Left out: `Modifier.animateEnterExit`, `AnimatedContent`, `Crossfade` and `animateContentSize`.
- **Interruptions**: when `visible` flips back mid-animation, the animations turn round from where they are, with no jump. When the `AnimatedVisibility` leaves the composition mid-exit, its content goes at once, as in Compose. Exiting content takes no input (`Rwidget_set_hit_testable(false)`), since a render transform moves only the drawing. Entering content takes input at its final place, as Raven's transitions do.
- **`Modifier.graphicsLayer`**, a small version: `graphicsLayer(alpha, translationX, translationY, scaleX, scaleY, transformOrigin)` and its lambda form `graphicsLayer { }`, over the same render transform. It lets apps do Compose's scroll-linked effects, such as [Gestures and drag: nested scroll](0290-gestures-and-drag-nested-scroll.md)'s collapsing header. Left out: rotation, shadows, clip shapes and render effects.
- **Section 12**: the rows for ignored enter specs and `fadeOut`-only exits go. New port-gap rows: exiting content takes no input; `graphicsLayer` has no rotation, shadow, clip shape or render effect; no `AnimatedContent`, `Crossfade`, `animateContentSize` or `animateEnterExit`.
- **Batch 12's proof**: headless tests, since no C example uses popups or exit animations. With `mainClock.autoAdvance` off, they check values partway through each transition, a flip mid-exit turning round, removal mid-exit, no input while exiting, and `graphicsLayer`. A command-palette sample (a `Popup` search box whose results animate) can follow if a sample needs it.
