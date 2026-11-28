---
status: closed
---

# samples/blocks

A compose-raven sample of its own proving BlockEditor: a turtle. Spec: [10: samples/blocks](../../spec.md#samplesblocks-phase-5). Planned in [Specialist widgets: BlockEditor](0278-specialist-widgets-blockeditor.md).

**Depends on:** [Specialist widgets: BlockEditor, the composable](0285-specialist-widgets-blockeditor-the-composable.md).

## Deliverables

- [x] `samples/blocks`: kinds for move, turn, pen up and down, repeat and if; Run stepping through the clicked script with each block glowing; a `Canvas` drawing the path; the program in a `rememberSaveable` string.
- [x] A headless test running a script and checking the path.
- [x] The roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28, in `samples/blocks`. Batch nine, specialist widgets, is built with it.

- **Kinds**: a hat ("when Run is clicked"), move, turn, pen down, pen up, repeat, if, and a "pen is
  down" condition, in four coloured categories.
- **The program** is held in a `rememberSaveable` string. It starts as a square, a step aside with
  the pen up, and a long move only if the pen is down.
- **Running**:
  - A script click picks the script (`onScriptClick`).
  - Run reads the tree (`state.scripts()`), and a pure `trace` unrolls it into steps: repeats
    unrolled, conditions read as the turtle is at that point, at most 10,000 steps.
  - A `LaunchedEffect` applies the steps one by one, each block glowing for its step.
  - The `Canvas` draws the pen's segments and the turtle. Clear empties it.
- **`BlocksTest`** (2):
  - the script picked by an injected click and run with Run, the square drawn, the turtle stepped
    aside with its pen up, the long move skipped, Clear;
  - the trace's steps, and the condition taken with the pen down.
- The roadmap's sample table, `compose/README.md` and `api-coverage.md` (the BlockEditor row) name
  it.
