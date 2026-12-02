---
status: closed
---

# Testing: several windows, dialogs and popups

`runRavenTest` beyond one window. Spec: [9: Public test module](../spec.md#public-test-module-phase-4) and section 12. Planned in [Windows: tests of several windows](archive/0297-windows-tests-of-several-windows.md).

**Depends on:** [samples/workspace: the Tasks panel](archive/0354-samples-workspace-the-tasks-panel.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `onWindow(title: String)` and `onWindow(index: Int)` giving a `WindowInteraction`: its finders limited to that window; `pressKey`, `clickOpenMenuItem`, `openMenuCount`, `performExternalDrop` and `performMouseInput`; `performClose()` through `Rwindow_close`; `assertTitleEquals`, `assertExists`, `assertDoesNotExist`.
- [x] `windowCount()` and `assertWindowCount(n)` on the test; the test's finders still searching every window.
- [x] Top-level window actions with several windows open failing with "2 windows are open: use onWindow(title)".
- [x] `onDialog()` and `onPopup()` (on the test and on a window): finders limited to the top dialog or popup, `performDismiss()` (Escape), `performClickOutside()` on a popup; popup roots joining the roots finders search.
- [x] `exitApplication()` inside a test closing every window without ending its body; `assertApplicationExited()`; the leak checks covering windows closed during the test.
- [x] `RavenTestTest`: two windows by title, a window opened and closed with `performClose()` (and a refusal), the error with two windows, a dialog and a popup in their scopes, the application exiting; `samples/notepad`'s dialog test moved to `onDialog()`.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`Windows.kt`** in `compose-raven-test`: `NodeFinders` (the finders over a set of roots), `WindowActions` (the window actions, and `onDialog()`/`onPopup()` limited to the window), `WindowInteraction` (`onWindow(title)`, `onWindow(index)`: finders over the window's roots, actions, `performClose()` through `Rwindow_close`, `assertTitleEquals`, `assertExists`, `assertDoesNotExist`), `DialogInteraction` (`performDismiss()`: Escape) and `PopupInteraction` (`performDismiss()`, `performClickOutside()`). `RavenTestScope` is a `WindowActions` over every root, with `windowCount()`, `assertWindowCount(n)` and `assertApplicationExited()`.
- **Several windows**: `singleWindow()` fails with "2 windows are open: use onWindow(title)" (or "no window is open"); the lookups in `compose-raven-ui-test` take the roots to search (`allRoots` by default); the host exposes `popupRoots`.
- **Exiting**: `setApplicationContent`'s content has an `ApplicationScope` receiver; its `exitApplication()` stops composing it, closing every window, and frames go on with no window left (so `TrayTest` now checks that Raven stops running without the test failing). The leak checks cover windows closed during a test, as their compositions are disposed before the end.
- **Tests**: `RavenTestTest` (4 new): two windows by title and index, the error with two; a window closed by `performClose()` and one refusing; a dialog and a popup in their scopes, dismissed by Escape and a click outside; the application exiting and the test going on. `samples/notepad`'s dialog tests use `onDialog()`. Every module's `macosArm64Test` passes.
