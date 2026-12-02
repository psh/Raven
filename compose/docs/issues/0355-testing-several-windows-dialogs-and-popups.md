---
status: open
---

# Testing: several windows, dialogs and popups

`runRavenTest` beyond one window. Spec: [9: Public test module](../spec.md#public-test-module-phase-4) and section 12. Planned in [Windows: tests of several windows](archive/0297-windows-tests-of-several-windows.md).

**Depends on:** [samples/workspace: the Tasks panel](archive/0354-samples-workspace-the-tasks-panel.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `onWindow(title: String)` and `onWindow(index: Int)` giving a `WindowInteraction`: its finders limited to that window; `pressKey`, `clickOpenMenuItem`, `openMenuCount`, `performExternalDrop` and `performMouseInput`; `performClose()` through `Rwindow_close`; `assertTitleEquals`, `assertExists`, `assertDoesNotExist`.
- [ ] `windowCount()` and `assertWindowCount(n)` on the test; the test's finders still searching every window.
- [ ] Top-level window actions with several windows open failing with "2 windows are open: use onWindow(title)".
- [ ] `onDialog()` and `onPopup()` (on the test and on a window): finders limited to the top dialog or popup, `performDismiss()` (Escape), `performClickOutside()` on a popup; popup roots joining the roots finders search.
- [ ] `exitApplication()` inside a test closing every window without ending its body; `assertApplicationExited()`; the leak checks covering windows closed during the test.
- [ ] `RavenTestTest`: two windows by title, a window opened and closed with `performClose()` (and a refusal), the error with two windows, a dialog and a popup in their scopes, the application exiting; `samples/notepad`'s dialog test moved to `onDialog()`.
- [ ] The spec's sections checked against what was built.
