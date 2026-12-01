---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Windows: tests of several windows

## Question

How `runRavenTest` reaches beyond a single window: `onWindow(title)`, `onDialog()` and tests of `application { }` with several windows opening and closing, under the null window system. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **No Raven change.** Raven already has what is needed: `Rwindow_close` asks to close a window as its close button does (the close callback, Compose's `onCloseRequest`, may refuse), along with `Rwindow_get_title` and `Rwindow_is_active`, and the null window system hosts several windows. Compose's own test API is single-window, so the shape is compose-raven's.
- **`onWindow(title: String)` and `onWindow(index: Int)`** (in the order the windows opened) give a `WindowInteraction` with:
  - the finders, limited to that window (`onNodeWithText`, `onNodeWithTag`, `onNode`, and the rest);
  - the window's actions: `pressKey`, `clickOpenMenuItem`, `openMenuCount`, `performExternalDrop`, and `performMouseInput` at a point in the window;
  - `performClose()`, through `Rwindow_close`, so `onCloseRequest` decides;
  - `assertTitleEquals`, `assertExists` and `assertDoesNotExist`.

  `windowCount()` and `assertWindowCount(n)` are on the test. The test's own finders still search every window, as they do today.
- **Top-level window actions with several windows open** fail with "2 windows are open: use onWindow(title)" rather than guessing the active window, which the null window system may not track as a real one does. With one window, nothing changes.
- **`onDialog()` and `onPopup()`**: the top dialog, or popup ([Popups and motion: Popup](0291-popups-and-motion-popup.md)), of the window (`onWindow(…).onDialog()`), or of the only window. They have the finders limited to its root, `performDismiss()` (Escape, so `onDismissRequest`), and `assertExists`/`assertDoesNotExist`. A popup also has `performClickOutside()`. Popup roots join the roots finders search (windows, islands, dialogs).
- **Opening, closing and exiting**: under `setApplicationContent { }`, windows open and close from the app's state, and `waitForIdle()` covers a window just opened. `exitApplication()` inside a test closes every window without ending the test body: `windowCount()` is then 0 and `assertApplicationExited()` passes. The leak checks run at the end as now, and also cover windows closed during the test.
- **Proof**: tests of the harness in `RavenTestTest`: an application with two windows reached by title; a second window opened from a button and closed with `performClose()`, including a refusal from `onCloseRequest`; a window action failing with two windows open; a dialog and a popup in their scopes; and the application exiting. `samples/notepad`'s dialog test moves to `onDialog()`. Batch 14's sample or test app is chosen in [Windows: Navigation 3 scenes](../0299-windows-navigation-3-scenes.md), its last decision ticket.
