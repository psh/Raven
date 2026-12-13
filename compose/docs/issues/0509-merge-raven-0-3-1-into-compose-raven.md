---
status: open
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

- [ ] `git merge main` on `compose-raven`. `git merge-tree` finds 38 files changed on both sides:
      the generated bindings (regenerate them), `README.md`, `docs/XML.md`,
      `examples/CMakeLists.txt`, `tests/CMakeLists.txt`, `raven_widget.h` (the new `R_WIDGET_*`
      after the fork's), `widget.h`, `registry.c`, `window.c`, `touch.c`, `accessibility.c`,
      `null_platform.c`, `common.h`, `label.c`, `markdown.c`, `table.c` (upstream reshaped it for
      TreeTable; keep the fork's cell tooltips, 0413), `text_editor.c`, `text_input.c` and
      `gen_odin_wrapper.py`. Where both sides built the same thing, keep upstream's and let the fork
      follow, and say so in the merge commit.
- [ ] `compose-raven-native`'s `raven.def` links what the media backend needs on macOS
      (AVFoundation, CoreMedia, CoreVideo), and the linker check passes.
- [ ] Raven's own tests and every compose module's `macosArm64Test` pass, with `RAVEN_PDFIUM` set.
      Check what changed under the bindings by behaviour alone: a Label's link tooltip against
      `MarkdownText`'s `onLinkClick` and tooltips, the reshaped Table against `Table`'s tests.
- [ ] `tools/never-mapped.txt` gains what a Compose binding won't map: `Rtest_set_fake_media` (the C
      test API), `Rdevice_set_restored_callback` and `Rhost_service_restored` (the mobile headers).
- [ ] [`api-coverage.md`](../api-coverage.md) rerun with `tools/api-coverage.sh` after the merge: the
      summary, the header rows (new: TreeTable, the media player and VideoView in
      `raven_controls.h`; RichTextEditor in `raven_text_editor.h`; MermaidView in `raven_tools.h`;
      remembering in `raven_window.h`), the widget types (58 to 62), and the ceiling, with the
      functions left counted against tickets 0510 to 0515.
