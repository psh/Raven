---
status: closed
---

# Merge Raven 0.3.1 into compose-raven

Upstream released Raven 0.3.1; `main` was fast-forwarded to it on 2026-12-13 (`e9553718..dd4e0aa0`,
137 commits, 182 new functions and 4 widget types). Merge `main` into `compose-raven`, as
`a0eaab62` did for the last upstream merge, so the coverage tickets after it can bind what came in.

## What came in

- **Widgets**: TreeTable (a Table whose rows nest), RichTextEditor, MermaidView (and Mermaid
  diagrams inside Markdown and Labels), VideoView over a media player.
- **Media**: `Rmedia_player_*` and `Rsound_*` over AVFoundation, Media Foundation and GStreamer.
- **DatePicker**: a range of two dates, several months shown, presets and limits.
- **Remembering**: `Rapp_set_id`, `Rwindow_set_remember`, `Rwidget_set_remember`, `Rstate_*`
  (windows and layout kept between launches, in one state file per app); `Rwindow_get_count` and
  `Rwindow_get_at`.
- **Mobile**: text selected with a finger (handles, the system's edit menu), answers of device
  requests made before a restart (`Rdevice_set_restored_callback`, `Rhost_service_restored`), the
  Swift helpers.
- **Behaviour only**: Markdown's `<u>`, a hovered Markdown link's address in a Label's tooltip, tree
  grid rows in accessibility, text-formatting and volume icons, the macOS wake-up event released on
  its own thread, GIF and font hardening.

## Deliverables

- [x] `git merge main` on `compose-raven`. `git merge-tree` finds 38 files changed on both sides:
      the generated bindings (regenerate them), `README.md`, `docs/XML.md`,
      `examples/CMakeLists.txt`, `tests/CMakeLists.txt`, `raven_widget.h` (the new `R_WIDGET_*`
      after the fork's), `widget.h`, `registry.c`, `window.c`, `touch.c`, `accessibility.c`,
      `null_platform.c`, `common.h`, `label.c`, `markdown.c`, `table.c` (upstream reshaped it for
      TreeTable; keep the fork's cell tooltips, 0413), `text_editor.c`, `text_input.c` and
      `gen_odin_wrapper.py`. Where both sides built the same thing, keep upstream's and let the fork
      follow, and say so in the merge commit.
- [x] `compose-raven-native`'s `raven.def` links what the media backend needs on macOS
      (AVFoundation, CoreMedia, CoreVideo), and the linker check passes.
- [x] Raven's own tests and every compose module's `macosArm64Test` pass, with `RAVEN_PDFIUM` set.
      Check what changed under the bindings by behaviour alone: a Label's link tooltip against
      `MarkdownText`'s `onLinkClick` and tooltips, the reshaped Table against `Table`'s tests.
- [x] `tools/never-mapped.txt` gains what a Compose binding won't map: `Rtest_set_fake_media` (the C
      test API), `Rdevice_set_restored_callback` and `Rhost_service_restored` (the mobile headers).
- [x] [`api-coverage.md`](../../api-coverage.md) rerun with `tools/api-coverage.sh` after the merge: the
      summary, the header rows (new: TreeTable, the media player and VideoView in
      `raven_controls.h`; RichTextEditor in `raven_text_editor.h`; MermaidView in `raven_tools.h`;
      remembering in `raven_window.h`), the widget types (58 to 62), and the ceiling, with the
      functions left counted against tickets 0510 to 0515.

## Resolution

Merged on 2026-12-13. Where both sides built the same thing, upstream's is kept and the fork follows:

- **The window list**: the fork's `Rwindow_get(index)` (0168) and upstream's `Rwindow_get_at` are
  one function, upstream's, which also leaves out an inspector's window and the camera housing's
  island; `raven_test.h`, `driver.c`, `test_idle.c`, raven-mcp, compose-raven-test and
  `agent-skills.md` call it now. `Rwindow_get_count` was declared on both sides; upstream's stays.
- **`raven_widget.h`**: upstream's four types (MERMAID_VIEW, TREE_TABLE, RICH_TEXT_EDITOR,
  VIDEO_VIEW) keep their values; the fork's `R_WIDGET_VECTOR_MAP` moves after them, last, as its
  class is last in `registry.c` (under `RAVEN_WITH_VECTOR_MAP`).
- **`table.c`**: upstream moved the Table's struct to `table.h` for TreeTable; the fork's fields
  (the column resized callback, the cell tooltip callback of 0413) go with it there.
- **Markdown**: the span flags are in `common.h` now (upstream's), with the same values as the
  fork's; `rvn_md_from_spans` (a Label's styled spans) and upstream's Mermaid functions both stay,
  and the fork's painting (lines cut with an ellipsis, a span's colours) keeps upstream's `<u>`.
  A Label parses its text with the fork's spans and turns Mermaid on or off as upstream's does.
- **Touch**: on a phone, upstream's text selection with a finger comes first; elsewhere a long press
  in a text field stays the fork's drag. `test_text_touch`'s `test_desktop_unchanged` expected a
  right click there, and now expects the caret moved, with no word, handles or menu.
- **Accessibility**: a TreeTable counts its rows as a Table, a TreeView its shown rows as the fork
  does, and both the vector map's markers and upstream's calendar days are pressed.
- The text input and the code editor keep the fork's drop target and gain upstream's finger
  selection; the null platform keeps both new fields; `docs/XML.md`, `README.md`,
  `examples/CMakeLists.txt` and `tests/CMakeLists.txt` keep both sides.
- **Bindings**: regenerated with `tools/bindgen/bindgen.py` (1,933 functions); `gen_odin_wrapper.py`
  knows both sides' flag enums.
- **`raven.def`**: nothing to add. Raven opens AVFoundation at run time (`dlopen`), so an app links
  only Foundation, already there.
- **`never-mapped.txt`**: nothing to add either. `Rtest_set_fake_media`, `Rdevice_set_restored_callback`
  and `Rhost_service_restored` are in headers it lists whole.

Verified: Raven's 126 tests pass (`ctest`, with `RAVEN_PDFIUM`), and every compose module's
`macosArm64Test` passes (`./gradlew macosArm64Test --continue`). `api-coverage.md` rerun: 1,186 of
1,972 functions used, 1,186 of the 1,366 a Compose binding can use (87%), 55 of 62 widget types.
The window list was the fork's already, so 177 functions are left for 0510 to 0515 (0515 has 15,
not 17). `api-coverage.sh` also names 5 functions `never-mapped.txt` lists that are used
(`Rtext_input_set_input_type`, `Rtext_input_set_return_key`, `Rsize_box_set_aspect_ratio`,
`Rtheme_get_system_dark`, `Rwindow_is_key_down`); that was so before the merge.
