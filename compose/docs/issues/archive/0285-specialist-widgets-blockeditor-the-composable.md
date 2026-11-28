---
status: closed
---

# Specialist widgets: BlockEditor, the composable

Bind Raven's BlockEditor as `BlockEditor(program, onProgramChange, kinds, ...)` with a
`BlockEditorState`. Spec: [8: BlockEditor](../../spec.md#blockeditor-phase-5) and section 12. Planned in [Specialist widgets: BlockEditor](0278-specialist-widgets-blockeditor.md).

**Depends on:** [samples/studio](0284-samples-studio.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `BlockEditor(program, onProgramChange, kinds, modifier, state, categoryColors, palette, onScriptClick, onContextMenu)` over `Rblock_editor_*`: the program saved on each change and loaded when the app's differs.
- [x] `BlockKind`, `BlockShape`, slot options and visibility, diffed by name.
- [x] `BlockEditorState`: `scripts()` and `Block`, `glow`, `select`, `setView`, `view()`.
- [x] Headless tests: load and read back, a user's change reported, a refused change loaded back, the snapshot, glow, kinds added and relabelled.
- [x] The XML translator's `<BlockEditor>` with `<Kind>` and `<Category>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the BlockEditor row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui's `BlockEditorBinding.kt`**:
  - `BlockEditorProgram`, a controlled value: read with `Rblock_editor_save`, written with
    `Rblock_editor_load`.
  - `BlockEditorChanged` passes the saved text on and marks the program. Raven fires it once per
    edit: a drop, a field closed, a menu choice, a deletion.
  - `BlockEditorScriptClicked` and `BlockEditorContext`.
- **foundation's `BlockEditor.kt`**:
  - `BlockShape`, `BlockKind`, `Block`, `BlockEditorView`, `BlockEditorState` and `BlockEditor`.
  - Kinds are kept by name. They are added, relabelled, shown and hidden, and their slot options
    set when they change. A kind left out of the list leaves the palette. A new shape or category
    is warned about, since Raven fixes both when it makes the kind.
  - The kinds go in before the program, whose blocks are of them.
  - `scripts()` reads the tree through Raven's getters.
- **Two additions to the spec**: `clearSelection()`, and the view as
  `BlockEditorView(origin, zoom)` (the canvas point at the top left, as Raven's pan is).
- **`BlockEditorTest`** (3), on a hand-written program in Raven's saved form:
  - a program loaded and read back as a tree: next, a body, an input, the values;
  - a deletion with Delete reported with the new text, refused (loaded back), taken, and the app's
    own program loaded;
  - a kind relabelled in place keeping its value and a kind added, a script click and a right
    click injected, glow and the view.
  
  A program built with `Rblock_editor_add_block` in a detached editor saved as empty, so the
  tests write the text themselves.
- **The XML translator**: `<BlockEditor>` becomes `BlockEditor(program, ...)`.
  - `<Kind>` (or `<Block>`) gives `kinds` and `<Category>` gives `categoryColors`. `Palette`
    becomes a parameter.
  - The program is hoisted text, empty to start with. `Zoom` is noted for the state.
- **`api-coverage.md`**: the BlockEditor row built; 894 of 1,709 functions (52%), 55 of 58 widget
  types.
