# Raven API coverage

How much of Raven's C API compose-raven binds, what it leaves out on purpose, and the gaps an app
would notice, each with its ticket or its place on the [roadmap](roadmap.md). It began as a review
on 2026-11-14 at `fdfca11`; this file replaces it and is kept in step with the work.

**Keeping it in step**: when a ticket that binds Raven API closes, mark its row here in the same
change, and rerun [`tools/api-coverage.sh`](../tools/api-coverage.sh) to refresh the numbers and
the table. A gap found later gets a row and a ticket, or a line on the roadmap.

*Last updated 2026-12-13, with [Coverage: remembered windows and state](issues/archive/0515-coverage-remembered-windows-and-state.md) (`Window(remember)`, `RememberedState`, `rememberStoredString` and `application(appId)`: 10 of its 15 bound, 2 counted as getters, 3 written off), the last of Raven 0.3.1's: 1,313 used, all of the usable API again. It also corrected `never-mapped.txt`: 5 functions listed there that are used came out, and 3 getters nothing listed went in (`Rlabel_get_max_lines`, `Rlabel_get_overflow`, `Rpanel_get_justify`, unaccounted for since before the merge). Before it the same day, [Coverage: date ranges](issues/archive/0514-coverage-date-ranges.md) (`DateRangePicker` and `DatePreset`: 10 of its 14 bound, 3 counted as getters, 1 written off; 1,303 used, 99%). Before it the same day, [Coverage: video and sound](issues/archive/0513-coverage-video-and-sound.md) (`MediaPlayer`, `rememberMediaPlayer`, `VideoView`, `VideoViewState` and `Sounds`: 36 of its 46 bound, 8 counted as getters and a create, 2 written off; 1,293 used, 98%). Before it the same day, [Coverage: Mermaid](issues/archive/0512-coverage-mermaid.md) (`MermaidView`, `MermaidViewState`, `Mermaid.check` and `MarkdownText(mermaid)`: 19 of its 25 bound, 5 counted as getters and a create, 1 written off; 1,257 used, 94%). Before it the same day, [Coverage: RichTextEditor](issues/archive/0511-coverage-richtexteditor.md) (`RichTextEditor` and `RichTextEditorState`: 42 of its 46 bound, 3 counted as getters and a create, 1 written off; 1,238 used, 92%). Before it the same day, [Coverage: TreeTable](issues/archive/0510-coverage-treetable.md) (`TreeTable` over Raven's virtual tree table: 10 of its 31 bound, 17 counted as getters and one by one, 4 written off; 1,196 used, 89%). Before it the same day, [Merge Raven 0.3.1 into compose-raven](issues/archive/0509-merge-raven-0-3-1-into-compose-raven.md): 180 functions and 4 widget types declared, none bound yet, so the share a Compose binding can use fell to 87% (1,186 of 1,366); the 177 it can map are filed as 0510 to 0515 ([Ceiling](#ceiling)). Before it, on 2026-12-09, [Raven: NodeGraph link waypoints](issues/archive/0429-raven-nodegraph-link-waypoints.md) (`GraphLink.waypoints` over `Rnode_graph_set_link_waypoints`, its getter never mapped; 1,159 used, all of the usable API). Before it, on 2026-12-08, [Coverage: touch, pen and trackpad](issues/archive/0427-coverage-touch-pen-and-trackpad.md) done, the last of the coverage tickets (1,158 used, all of the usable API). Before it the same day, [Coverage: clipboard](issues/archive/0426-coverage-clipboard.md) (1,150 used, 99%). Before it the same day, [Coverage: drag out of the window](issues/archive/0425-coverage-drag-out-of-the-window.md) (1,142 used, 99%). Before it the same day, [Coverage: notifications](issues/archive/0424-coverage-notifications.md) (1,136 used, 99%). Before it the same day, [Coverage: shell](issues/archive/0423-coverage-shell.md) (1,129 used, 98%). Before it the same day, [Coverage: accessibility](issues/archive/0422-coverage-accessibility.md) (1,120 used, 97%). Before it the same day, [Coverage: theming](issues/archive/0421-coverage-theming.md) (1,115 used, 97%). Before it the same day, [Coverage: window](issues/archive/0420-coverage-window.md) (1,108 used, 96%). Before it the same day, [Coverage: images and textures](issues/archive/0419-coverage-images-and-textures.md) (1,098 used, 95%). Before it the same day, [Coverage: spell checking](issues/archive/0418-coverage-spell-checking.md) (1,081 used, 94%). Before it the same day, [Coverage: CodeEditor](issues/archive/0417-coverage-codeeditor.md) (1,066 used, 93%). Before it, on 2026-12-07, [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) (1,034 used, 90%). Before it the same day, the ceiling counted ([Ceiling](#ceiling)) and the 159 functions left filed as twelve tickets. Before it the same day, Vector map: XML ([0314](issues/archive/0314-vector-map-xml.md): `<VectorMap>` in Raven's XML and the translator, `MapStyle.files`; no count moved). Before it, on 2026-12-03, compose-raven in the raven skill ([0188](issues/archive/0188-compose-raven-in-the-raven-skill.md), `Rwindow_save_preview` through `renderPreview`). Before it the same day, phase 5 done: every header's reasons checked against its unbound functions (`-u`), the totals row corrected, the widget table and the phase 5 section rewritten as what is left after it. Before it the same day, Raven: table cell tooltips (0413, `Rtable_set_cell_tooltip_callback`).*

## Summary

| | 2026-11-14 (`fdfca11`) | Now |
|---|---:|---:|
| Functions used | 370 of 1,157 (31%) | 1,313 of 1,972 (67%) |
| Of the functions a Compose binding can use ([Ceiling](#ceiling)) | | 1,313 of 1,313 (100%) |
| Widget types bound | 36 of 51 | 59 of 62 |

**Phase 5 is done** (2026-12-02): its eighteen batches are built, and with them every widget type
but four has a composable; the four left (Canvas, SizeBox, Switcher, UniformGrid) have Compose
idioms instead. compose-raven covers everything the ported samples need, but not all of Raven.
About 350 of the functions it doesn't call are deliberately unnecessary in a Compose binding, and
most of the rest are getters (Compose holds the state). Of the everyday features the review found
missing, all seven are bound. Raven grew on the fork too, by the changes in
[spec section 11](spec.md#11-required-raven-changes) (40 now), each bound by the ticket that
needed it; the UI driver (`raven_driver.h`) and the MCP library (`raven_mcp.h`) are bound almost
whole. What is left is listed under [After phase 5](#after-phase-5).

Merging upstream's `main` (2026-11-26) added 478 functions and 6 widget types that compose-raven
doesn't bind yet, so the percentage fell while what is bound stayed the same. Most of them are new
widgets (MapView, Chart, PdfView, Carousel, SystemWebView, DiffView), the C testing API
(`raven_testing.h`), Raven Script (`raven_script.h`), and the services of mobile devices
(`raven_device.h`, `raven_host.h`).

## Coverage by header

The raw percentages understate coverage: Compose holds state itself, so it rarely needs Raven's
getters, and whole headers (XML, host embedding, Emscripten) have no place in a Compose binding. **Adjusted** leaves out what a Compose binding will never map, as counted in [Ceiling](#ceiling):
used ÷ (declared − never mapped). A header with nothing it could map shows —.

| Header | Used | Declared | Coverage | Adjusted | Main reason for the rest |
|---|---:|---:|---:|---:|---|
| `raven_tools.h` | 181 | 257 | 70% | 100% | the block editor's blocks made, attached and moved one by one (the saved program stands for them) and the getters; the timeline's getters; NodeGraph's user data, `get_tag_at` (no click on a tag to report) and the getters; the diff view's rows, folds and scrolling to a row (Raven's display rows, which the app hasn't); a Mermaid view's text read from a file (the app reads it) and its getters |
| `raven_text_editor.h` | 116 | 140 | 83% | 100% | the theme's token colours (`LocalSyntaxTheme` around the app stands for them); the token at a position, lines and length, `set_syntax`, `set_markdown`, `is_completing`, the fold end and hidden lines, a match by index, getters (not needed); the rich text editor's selection callback (the state reads the selection each frame) |
| `raven_widget.h` | 66 | 90 | 73% | 100% | getters, a widget's classes set at once (`styleClass` adds and removes them), free-form slots (`Rslot_*`), hit testing (`pick`, `hit_test`, `find`), a widget's own context menu (`ContextMenuArea` stands for it), `set_visibility`, `clear_children`; `Rwidget_release_pointer` and `Rwidget_has_pointer_capture` (a gesture's capture ends with the release) |
| `raven_layout.h` | 46 | 71 | 65% | 100% | Switcher, SizeBox, Spacer and UniformGrid (Compose idioms; lazy grids lay out their own cells); TabView's tabs added one by one (`Tab` pages stand for them); `Rbackground_blur_create` (glass is applied to widgets), the border's padding and material; `Rscroll_box_set_offset` (`jump_to_offset` and the scroll hook stand for it); getters |
| `raven_resources.h` | 26 | 36 | 72% | 100% | textures from a URL (the app fetches the bytes) and whether an SVG is painted in `currentColor` (Raven's widgets tint it themselves); the built-in icon set, `Rfont_destroy` and the texture getters (not needed) |
| `raven_style.h` | 24 | 30 | 80% | 100% | theme colours one by one and `Rtheme_apply` (`RavenTheme` sets them together), following the system's dark mode (nothing on desktop; the mobile targets have none yet), getters |
| `raven_accessibility.h` | 22 | 24 | 92% | 100% | getters |
| `raven_draw.h` | 21 | 25 | 84% | 100% | springs (compose-raven animates with its own), the measure callback alone (`Rcustom_set_layout_callbacks` stands for it) |
| `raven_xml.h` | 15 | 64 | 23% | 100% | the XML loader, replaced by the composition; `compose-raven-xml` reads documents with Raven's parser |
| `raven_driver.h` | 14 | 14 | 100% | 100% | |
| `raven_mcp.h` | 13 | 13 | 100% | 100% | |
| `raven_vulkan.h` | 11 | 14 | 79% | 100% | textures shared between devices, the simulated device loss (a test hook) |
| `raven_locale.h` | 10 | 33 | 30% | 100% | keyed widgets, dates, numbers and time zones (Kotlin formats them) |
| `raven_viewport.h` | 8 | 9 | 89% | 100% | `get_pixel_size` (`onSizeChanged` reports it) |
| `raven_shader.h` | 6 | 14 | 43% | 100% | getters, effect lookup |
| `raven_controls.h` | 504 | 703 | 72% | 100% | the raster map's pixels given as RGBA (`set_tile`, PNG and JPEG bytes stand for it); both maps' `clear_tiles`, `clear_markers` (the list of markers stands for it), tile states and getters, and the vector map's `set_tile_zoom_range` (the source's zooms stand for it); the web view's native handle; a PDF document saved to a file (`buildPdf`'s bytes stand for it) and fonts added from a file; the chart's `push_value` (a new array stands for it) and hovered item; the toast's `get_count`, `get_text` and replace mode (`showSnackbar` stands for them); the Table's stored rows' checks and colours (its rows are virtual); the tile view's drag data given by the app (its indices turned into keys stand for it); the pickers' instants (kotlinx-datetime converts them); getters; the stored tree table's nodes and getters (TreeTable is virtual), its expand all and collapse all; a Label's Mermaid getter; a media player's pictures as a texture (a `VideoView` draws them) and its getters; a date range's instants (kotlinx-datetime converts them) |
| `raven_core.h` | 48 | 85 | 56% | 100% | allocator and memory, async tasks, the event loop, vsync, actions with parameters |
| `raven_window.h` | 80 | 126 | 63% | 100% | registered shortcuts (they fire XML's named actions; menu shortcuts and `onKeyEvent` stand for them); the platform text input and mobile insets, keyboard and back key; `set_continuous_redraw` (no continuous-redraw API, decided in phase 3); the drag, composition and back injections; getters; a widget's remembered state, and a window's saved or restored at once (Compose's state and `RememberedState.save` stand for them) |
| `raven_shell.h` | 45 | 60 | 75% | 100% | the dock area's panels added, moved and closed one by one (its saved layout stands for them), and their titles and close buttons set through the area (the panel's slot sets them) and closing that hides (a panel's `open` does it); the tray's position, the island's notch and other getters |
| `raven_dialogs.h` | 43 | 50 | 86% | 100% | `Rnotification_show` and the clicked callback (`Rnotification_show_desc` and the events callback stand for them); `Rdialog_run` (dialogs are suspend calls); files held in memory unregistered, and written |
| `raven_touch.h` | 14 | 25 | 56% | 100% | the touch and pen callbacks (fingers and the pen reach Compose as typed `REvent`s); getters |
| `raven_testing.h` | 0 | 32 | 0% | — | C UI tests (the Kotlin harness replaces them) |
| `raven_host.h` | 0 | 17 | 0% | — | host embedding and device services for embedders (not needed) |
| `raven_device.h` | 0 | 16 | 0% | — | permissions, pickers, camera, haptics, sharing (mobile) |
| `raven_script.h` | 0 | 12 | 0% | — | Raven Script, for XML documents (not needed) |
| `raven_emscripten.h` | 0 | 8 | 0% | — | web build (not needed) |
| `raven_backend.h` | 0 | 3 | 0% | — | backend registration (not needed) |
| `raven_android.h` | 0 | 1 | 0% | — | Android app glue (not needed) |
| **Total** | **1,159** | **1,767** | **65%** | **100%** | |

## Ceiling

Counted on 2026-12-07, from `tools/api-coverage.sh -u` for every header, and kept as the coverage
tickets close: the 608 unbound functions have no use in a Compose binding, so 1,159 can be used,
and all of them are: the raw figure is 65%. (First counted at 612 of 771, 994 of 1,153
used; [0416](issues/archive/0416-coverage-widget-details.md) bound 33 of its 50, wrote 17 off, and
used 7 that were counted as not needed; [0417](issues/archive/0417-coverage-codeeditor.md) bound 23
of its 25, wrote 2 off, and used 9 getters counted as not needed;
[0418](issues/archive/0418-coverage-spell-checking.md) bound its 9 and used 6 getters;
[0419](issues/archive/0419-coverage-images-and-textures.md) bound 13 of its 15, wrote 2 off, and used 4
counted as getters; [0420](issues/archive/0420-coverage-window.md) bound 9 of its 11, wrote 2 off, and used
1 getter; [0421](issues/archive/0421-coverage-theming.md) bound 7 of its 9 and wrote 2 off; [0422](issues/archive/0422-coverage-accessibility.md) bound its 4 and used 1 getter; [0423](issues/archive/0423-coverage-shell.md) bound 8 of its 11, wrote 3 off, and used 1 getter; [0424](issues/archive/0424-coverage-notifications.md) bound 7 of its 8, wrote 1 off with `Rnotification_show`, which it stopped using, and used 1 getter; [0425](issues/archive/0425-coverage-drag-out-of-the-window.md) bound 6 of its 7 and wrote 1 off; [0426](issues/archive/0426-coverage-clipboard.md) bound its 3 and used 5 getters; [0427](issues/archive/0427-coverage-touch-pen-and-trackpad.md) bound its 7 and used 1 getter.)

| Not needed | Functions |
|---|---:|
| Getters: Compose holds the state, writes it to Raven and rarely reads it back. One is bound when a feature needs it (a find bar's match count) | 298 |
| Whole headers: the XML loader, the C test API, Raven Script, host embedding, Emscripten, backend registration, Android glue, the mobile device services | 135 |
| One by one, where Compose gives the whole list or state: `Rlist_view_add_item`, `Rtable_add_row`, `Rmenu_add_separator`, `Rtoast_show`, the dock area's panels, the text of a button, a stored tree table's nodes | 58 |
| Written off in a coverage ticket, each with its reason there ([0416](issues/archive/0416-coverage-widget-details.md): instants kotlinx-datetime converts, stored rows, Raven's display rows, padding, a material `Modifier.material` sets, a look the binding fills; [0417](issues/archive/0417-coverage-codeeditor.md): the theme's token colours, which `LocalSyntaxTheme` gives; [0419](issues/archive/0419-coverage-images-and-textures.md): textures from a URL, an SVG's `currentColor` that Raven's widgets act on; [0420](issues/archive/0420-coverage-window.md): registered shortcuts, which fire XML's named actions; [0421](issues/archive/0421-coverage-theming.md): following the system's dark mode, a widget's classes set at once; [0423](issues/archive/0423-coverage-shell.md): a dock panel's title and close button set through the area, which its slot sets, and closing that hides, which a panel's `open` does; [0424](issues/archive/0424-coverage-notifications.md): `Rnotification_show` and the clicked callback, which the described notification and the events callback stand for; [0425](issues/archive/0425-coverage-drag-out-of-the-window.md): a tile view's drag data from the app, which its indices turned into keys stand for; [0510](issues/archive/0510-coverage-treetable.md): a tree table's expand all and collapse all, which the expanded set stands for, and revealing and selecting a stored node, which a virtual tree does through its rows; [0511](issues/archive/0511-coverage-richtexteditor.md): a rich text editor's selection callback, which the state's reading each frame stands for; [0512](issues/archive/0512-coverage-mermaid.md): a Mermaid view's text read from a file, which the app reads into `source`; [0513](issues/archive/0513-coverage-video-and-sound.md): a media player's pictures as a texture and their count, which a `VideoView` draws; [0514](issues/archive/0514-coverage-date-ranges.md): a range's instants, which kotlinx-datetime converts; [0515](issues/archive/0515-coverage-remembered-windows-and-state.md): a widget's remembered state and a window's saved and restored at once, which Compose's state and `RememberedState.save` stand for) | 43 |
| A Compose idiom or Kotlin does it: slots, Spacer, SizeBox and UniformGrid, springs, locale formatting and time zones, colour conversion, `Rdialog_run`, hit testing | 41 |
| Platform and event-loop internals: the allocator, `Rpoll_events`, vsync, async tasks, user handles | 28 |
| XML's named actions and lookups: `Raction_return_*`, `Rwidget_find`, `Rtr_*`, the locale's string tables | 20 |
| Per-type `R*_create`: every widget is made with `Rwidget_create` | 22 |
| The mobile app's lifecycle and soft keyboard: the back key, app events, input types | 14 |

The 159 that were left were filed as one ticket each, and all of them are done:

| Ticket | Functions |
|---|---:|
| ~~[Widget details](issues/archive/0416-coverage-widget-details.md)~~: done, 33 bound, 17 written off | 50 |
| ~~[CodeEditor: find, folding, cursors, completions, hover](issues/archive/0417-coverage-codeeditor.md)~~: done, 23 bound, 2 written off | 25 |
| ~~[Spell checking](issues/archive/0418-coverage-spell-checking.md)~~: done, 9 bound | 9 |
| ~~[Images and textures](issues/archive/0419-coverage-images-and-textures.md)~~: done, 13 bound, 2 written off | 15 |
| ~~[Window](issues/archive/0420-coverage-window.md)~~: done, 9 bound, 2 written off | 11 |
| ~~[Theming](issues/archive/0421-coverage-theming.md)~~: done, 7 bound, 2 written off | 9 |
| ~~[Accessibility](issues/archive/0422-coverage-accessibility.md)~~: done, 4 bound | 4 |
| ~~[Shell](issues/archive/0423-coverage-shell.md)~~: done, 8 bound, 3 written off | 11 |
| ~~[Notifications](issues/archive/0424-coverage-notifications.md)~~: done, 7 bound, 1 written off | 8 |
| ~~[Drag out of the window](issues/archive/0425-coverage-drag-out-of-the-window.md)~~: done, 6 bound, 1 written off | 7 |
| ~~[Clipboard](issues/archive/0426-coverage-clipboard.md)~~: done, 3 bound | 3 |
| ~~[Touch, pen and trackpad](issues/archive/0427-coverage-touch-pen-and-trackpad.md)~~: done, 7 bound | 7 |

They were worked in that order. Each was built with tests, and a sample shows it only where one
already fitted.

Raven 0.3.1 (merged 2026-12-13) declared 180 more; the 177 a Compose binding can map are filed the
same way:

| Ticket | Functions |
|---|---:|
| ~~[TreeTable](issues/archive/0510-coverage-treetable.md)~~: done, 10 bound, 4 written off, 17 not needed | 31 |
| ~~[RichTextEditor](issues/archive/0511-coverage-richtexteditor.md)~~: done, 42 bound, 1 written off, 3 not needed | 46 |
| ~~[Mermaid](issues/archive/0512-coverage-mermaid.md)~~: done, 19 bound, 1 written off, 5 not needed | 25 |
| ~~[Video and sound](issues/archive/0513-coverage-video-and-sound.md)~~: done, 36 bound, 2 written off, 8 not needed | 46 |
| ~~[Date ranges](issues/archive/0514-coverage-date-ranges.md)~~: done, 10 bound, 1 written off, 3 not needed | 14 |
| ~~[Remembered windows and state](issues/archive/0515-coverage-remembered-windows-and-state.md)~~: done, 10 bound, 3 written off, 2 not needed | 15 | What [After phase 5](#after-phase-5) said was waiting for an app was among them.

## Not needed by design

The reasons, for the 612 counted in [Ceiling](#ceiling):

- **The XML loader** (64): the composition replaces the XML. Named actions are bound only as far as
  MCP needs them ([Raven's actions as tools](issues/archive/0177-ravens-actions-as-tools.md));
  lambdas replace `Raction_bind` in an app.
- **Most getters**: Compose holds the state, so the binding writes to Raven and rarely reads back.
- **Per-type `R*_create` functions**: the binding creates every widget through the generic
  `Rwidget_create`.
- **Containers with a Compose idiom**: Switcher is an `if`, SizeBox and Spacer are modifiers.
- **Platform internals**: host embedding, Emscripten, Android glue, backend registration,
  allocator hooks, `Rpoll_event`. Coroutines cover `Rparallel_for` and `Rtask_run_async`.
- **Raven Script** (`raven_script.h`, 12): scripts of XML documents; Kotlin is the app's language.
- **The C testing API** (`raven_testing.h`, 32): compose-raven's tests drive the UI through its
  Kotlin harness and the UI driver instead. The cinterop has the header since
  [0513](issues/archive/0513-coverage-video-and-sound.md), whose tests play Raven's fake media
  (`Rtest_set_fake_media`); no main source calls it.
- **`raven_test.h`**: header-only C test helpers, which the Kotlin harness replaces; it declares no
  library API, so it isn't counted.

## Gaps

The gaps fall into four kinds, from small features an app expects to whole widgets nobody has
needed yet.

### Everyday features

Each is small, and an app would notice it missing. The review proposed doing them ahead of the
phase 5 design pass, since none needs new design; they were all done on 2026-11-25.

| Feature | Raven API | compose-raven | Status |
|---|---|---|---|
| Clipboard | `Rclipboard_get_text`, `_set_text` | `LocalClipboardManager` | **Done** ([0193](issues/archive/0193-clipboard.md)) |
| Password fields, max length, Enter to submit | `Rtext_input_set_password`, `_set_max_length`, `_set_committed_callback` | `PasswordVisualTransformation`, `TextField(maxLength)`, `KeyboardActions(onDone)` | **Done** ([0194](issues/archive/0194-password-max-length-and-submit-on-textfield.md)) |
| Selectable label text | `Rlabel_set_selectable` | `SelectionContainer`, `DisableSelection` | **Done** ([0195](issues/archive/0195-selectable-text.md)) |
| Scroll a widget into view | `Rwidget_scroll_into_view` | `BringIntoViewRequester` | **Done** ([0196](issues/archive/0196-bring-into-view.md)) |
| Window operations | `Rwindow_focus`, `_center`, `_hide`, `_request_attention`, `_set_picture_in_picture`, `Rwidget_set_window_drag` | `Window(visible)`, `WindowPosition.Aligned`, `WindowPlacement.PictureInPicture`, `LocalWindowController`, `WindowDraggableArea` | **Done** ([0197](issues/archive/0197-window-operations.md)) |
| System accessibility settings | `Raccessibility_get_reduce_motion`, `_high_contrast`, `_text_scale`, `_is_screen_reader_active`, `_get_system_settings` | `LocalAccessibilitySettings`; the host follows the system while the app runs | **Done** ([0198](issues/archive/0198-system-accessibility-settings.md)) |
| UI scale | `Rget_ui_scale`, `Rset_ui_scale` | `RavenUiScale.value` | **Done** ([0199](issues/archive/0199-ui-scale.md)) |

Found while doing them:

| Feature | Needs | Status |
|---|---|---|
| Leading and trailing icons on `TextField` (a password toggle, a search glass, a clear button) | two Raven changes: `Rtext_input_set_insets`, `Rwidget_set_focus_on_click` | **Done** ([0200](issues/archive/0200-leading-and-trailing-icons-on-textfield.md)) |
| The XML translator emitting `Password`, `MaxLength` and a TextInput's action | translator only | **Done** ([0201](issues/archive/0201-textinputs-password-maxlength-and-action-in-the-translator.md)) |
| `Icon`, tinted exactly, for any icon from fonts.google.com/icons | a Raven change: `Rtexture_create_mask_from_file_async` | **Done** ([0221](issues/archive/0221-raven-mask-textures.md), [0222](issues/archive/0222-icon-and-googles-icons.md)) |
| Scroll-linked effects (collapsing toolbars) | two Raven changes: a pre-scroll callback for `Modifier.nestedScroll`, and the drawn scroll offset | Built: [Nested scroll: nestedScroll and the drawn scroll position](issues/archive/0331-nested-scroll-nestedscroll-and-the-drawn-scroll-position.md), over fork changes 21 and 22 |
| Raven's HTML copy | `Rclipboard_set_html`; Compose's `ClipboardManager` has nothing for it | Not planned |

### Whole areas with no binding

- **Localisation and right-to-left**: no longer unbound. Built in batch fifteen ([Direction: LayoutDirection, absolute alignment and padding](issues/archive/0365-direction-layoutdirection-and-absolute-alignment.md),
  [Localisation: strings and RavenLocale](issues/archive/0366-localisation-strings-and-ravenlocale.md)):
  9 of `raven_locale.h`'s 33 (`Rtr`, `Rtr_plural`, the languages, `Rlocale_load_csv_from_memory`
  and the changed callback); the keyed widgets and Raven's date, number and time-zone formatting
  are left to Kotlin.
- **Touch, pen and gestures**: no longer unbound. Mouse gestures are built from batch eleven
  ([Gestures: pointerInput and PointerEvent in Compose's shape](issues/archive/0319-gestures-pointerinput-and-pointerevent-in-composes-shape.md));
  touch and pen were built in batch sixteen, from [Touch and pen: pointer types, pressure and test input](issues/archive/0377-touch-and-pen-pointer-types-pressure-and-test-input.md)
  to [samples/sketch](issues/archive/0380-samples-sketch.md). Fingers and the pen reach
  `pointerInput` as typed `REvent`s (pointer type, pressure, tilt), so 6 of `raven_touch.h`'s 25
  are used: the gesture callback, the long press, and the injection the tests drive.
- **Drag and drop inside the app**: built in batch eleven,
  [Drag and drop: dragAndDropSource and dragAndDropTarget](issues/archive/0325-drag-and-drop-dragandropsource-and-draganddroptarget.md)
  and [Drag and drop: TreeView and TileView](issues/archive/0326-drag-and-drop-treeview-and-tileview.md). Left: dragging out of the
  window (`Rdrag_begin_external`), and a picture under the pointer.
- **Toasts and jump lists**: the tray and plain system notifications are bound ([Small widgets: Tray and notifications](issues/archive/0231-small-widgets-tray-and-notifications.md)), and the taskbar's progress, badge and Dock menu ([Small widgets: taskbar progress, badge and Dock menu](issues/archive/0232-small-widgets-taskbar-progress-badge-and-dock-menu.md)); Toast is bound as `SnackbarHost` ([Overlays and pagers: SnackbarHost](issues/archive/0257-overlays-and-pagers-snackbarhost.md)), and the jump list waits for the Windows target.
- **Raven popups** (`Rpopup_open`): built in batch twelve, [Popups: Popup](issues/archive/0337-popups-popup.md).

### Widgets bound in phase 5

These had no composable when the review was made; phase 5 bound them all. What each leaves out is in
its last column.

| Widget | Functions | Note | Status |
|---|---:|---|---|
| NodeGraph | 87 | specialist (`studio`) | built: [Specialist widgets: NodeGraph, the composable](issues/archive/0281-specialist-widgets-nodegraph-the-composable.md) and [Specialist widgets: NodeGraph extras](issues/archive/0282-specialist-widgets-nodegraph-extras.md), shown in [samples/studio](issues/archive/0284-samples-studio.md); node and pin styles by name and the active ring's colour in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md); user data, `get_*_at` and the getters left out; the view observed (`NodeGraphState.view`, over `Rnode_graph_set_view_changed_callback`) built in [NodeGraph: view observed](issues/archive/0400-nodegraph-view-observed.md); links routed through points (`GraphLink.waypoints`, over `Rnode_graph_set_link_waypoints`) in [Raven: NodeGraph link waypoints](issues/archive/0429-raven-nodegraph-link-waypoints.md) |
| Timeline | 59 | specialist (`studio`) | built: [Specialist widgets: Timeline, the composable](issues/archive/0283-specialist-widgets-timeline-the-composable.md), shown in [samples/studio](issues/archive/0284-samples-studio.md); track and item styles by name in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md); the getters left out |
| Table | 59 | sortable data grid; the one apps reach for first. With lazy virtualisation | built: [Lists at scale: Table](issues/archive/0235-lists-at-scale-table.md); several rows, a context menu, the row at a point and widths kept built in [Table: several rows, a context menu and column widths](issues/archive/0352-table-several-rows-a-context-menu-and-column-widths.md); editing, check and progress columns and frozen columns built in [Table: editing, column kinds and frozen columns](issues/archive/0353-table-editing-column-kinds-and-frozen-columns.md); cell tooltips built in [Raven: table cell tooltips](issues/archive/0413-raven-table-cell-tooltips.md); more in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) |
| Plot | 55 | charts; `examples/plot`. Needs a design decision first | built: [Charts: Plot and PlotState](issues/archive/0259-charts-plot-and-plotstate.md), shown in [samples/plot](issues/archive/0260-samples-plot.md); appending points, max points and series toggles built in [Plot: PlotSeriesData and controlled series visibility](issues/archive/0384-plot-plotseriesdata-and-controlled-series-visibility.md) (the toggled callback already Raven's); the mouse position left out; more in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) |
| Chart | 48 | dashboard charts: pie, donut, gauge, heatmap, sparkline. With Plot's design decision | built: [Charts: PieChart, Gauge, Heatmap and Sparkline](issues/archive/0261-charts-piechart-gauge-heatmap-and-sparkline.md), shown in [samples/charts](issues/archive/0262-samples-charts.md); `push_value`, `clear` and the hovered item left out, as are the getters |
| PdfView | 44 | PDF pages shown (PDFium at run time) and PDF documents written | built: [Documents: PdfView](issues/archive/0265-documents-pdfview.md), with the zoom callback of [Raven: PDF view zoom callback](issues/archive/0263-raven-pdf-view-zoom-callback.md); `Rpdf_is_available` is read only by the tests (the status says it); written and printed: [Printing and PDF documents: buildPdf and printPdf](issues/archive/0279-printing-and-pdf-documents-buildpdf-and-printpdf.md), shown in [samples/pdf](issues/archive/0280-samples-pdf.md); find built in [PdfView: find](issues/archive/0387-pdfview-find.md); links, the outline, page labels and metadata built in [PdfView: links, outline, page labels and metadata](issues/archive/0390-pdfview-links-outline-page-labels-and-metadata.md); a print's result (`PrintResult`, over `Rpdf_print_get_last_result`) built in [Printing: PrintResult](issues/archive/0403-printing-printresult.md) |
| BlockEditor | 36 | specialist, no example | built: [Specialist widgets: BlockEditor, the composable](issues/archive/0285-specialist-widgets-blockeditor-the-composable.md), shown in [samples/blocks](issues/archive/0286-samples-blocks.md); the blocks made, attached and moved one by one, and the getters left out; undeletable blocks in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) |
| MapView | 34 | raster slippy-map tiles with markers; compose-raven's vector map is `VectorMapView` ([Maps: VectorMapView](issues/archive/0273-maps-vectormapview.md)), which has the same flights, markers, coordinates and file tiles since [Vector map: features from upstream's MapView](issues/archive/0271-vector-map-features-from-upstreams-mapview.md) | built: [Maps: MapView over upstream's raster map](issues/archive/0274-maps-mapview-over-upstreams-raster-map.md), shown in [samples/map](issues/archive/0275-samples-map.md); `set_tile` (RGBA pixels), `clear_tiles`, the tile states and the getters left out |
| DiffView | 32 | two texts or a patch compared | built: [Documents: DiffView](issues/archive/0266-documents-diffview.md), shown in [samples/diff-view](issues/archive/0267-samples-diff-view.md); its rows (`get_row`, `get_row_text`, `expand`, the first visible row, `scroll_to_row`) and `get_change` left out, as are the getters |
| TileView | 29 | virtualised grid of items. With lazy virtualisation | built: [Lists at scale: TileView](issues/archive/0236-lists-at-scale-tileview.md); sections and the icon width in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md); drags and `get_item_at` built in [Drag and drop: TreeView and TileView](issues/archive/0326-drag-and-drop-treeview-and-tileview.md) |
| RichTextEditor | 46 | styled text edited, read and written as Markdown and HTML (Raven 0.3.1) | built: [Coverage: RichTextEditor](issues/archive/0511-coverage-richtexteditor.md); no sample fits it yet |
| MermaidView | 23 | Mermaid diagrams: flowchart, sequence, state, pie (Raven 0.3.1) | built: [Coverage: Mermaid](issues/archive/0512-coverage-mermaid.md), with `MarkdownText`'s diagrams; no sample fits it yet |
| VideoView | 14 | a media player's picture with its controls; with the players and sounds (Raven 0.3.1) | built: [Coverage: video and sound](issues/archive/0513-coverage-video-and-sound.md); no sample fits it yet |
| TreeTable | 31 | a Table whose rows nest (Raven 0.3.1) | built: [Coverage: TreeTable](issues/archive/0510-coverage-treetable.md), shown in `samples/sqlite-browser`'s schema |
| SystemWebView | 19 | the system's web engine in a view | built: [The web: WebView and WebViewState](issues/archive/0269-the-web-webview-and-webviewstate.md), shown in [samples/web-view](issues/archive/0270-samples-web-view.md); the native handle, calls with replies, navigation interception and drawing over the view built in [WebView: bridge, onNavigate and nativeHandle](issues/archive/0397-webview-bridge-onnavigate-and-nativehandle.md), over changes 34 to 36 |
| Carousel | 17 | pages swiped one at a time | built: [Overlays and pagers: HorizontalPager and VerticalPager](issues/archive/0253-overlays-and-pagers-horizontalpager-and-verticalpager.md); lazy pages built in [Pagers: lazy pages](issues/archive/0345-pagers-lazy-pages.md); more in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) |
| TimePicker | 15 | | built: [Small widgets: DatePicker and TimePicker](issues/archive/0227-small-widgets-datepicker-and-timepicker.md); more in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) |
| DatePicker | 27 | one date, or a range of two (Raven 0.3.1) | built: [Small widgets: DatePicker and TimePicker](issues/archive/0227-small-widgets-datepicker-and-timepicker.md); more in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md); `DateRangePicker` in [Coverage: date ranges](issues/archive/0514-coverage-date-ranges.md) |
| Toast | 13 | transient messages | built: [Overlays and pagers: SnackbarHost](issues/archive/0257-overlays-and-pagers-snackbarhost.md), over Raven change 15 |
| Rating | 8 | | built: [Small widgets: Rating, Pagination, Breadcrumb and VerticalSlider](issues/archive/0228-small-widgets-rating-pagination-breadcrumb-and-verticalslider.md) |
| Pagination | 6 | | built: [Small widgets: Rating, Pagination, Breadcrumb and VerticalSlider](issues/archive/0228-small-widgets-rating-pagination-breadcrumb-and-verticalslider.md) |
| Breadcrumb | 6 | | built: [Small widgets: Rating, Pagination, Breadcrumb and VerticalSlider](issues/archive/0228-small-widgets-rating-pagination-breadcrumb-and-verticalslider.md) |

Seven were designed by the [compose-raven phase 5 spec](issues/maps/0204-compose-raven-phase-5-spec.md)
map and the rest by [compose-raven phase 5 widgets](issues/maps/0241-compose-raven-phase-5-widgets.md);
their extras by [compose-raven phase 5 remaining fog](issues/maps/0287-compose-raven-phase-5-remaining-fog.md).

NodeGraph, Timeline and BlockEditor alone are 182 functions, about 10% of Raven's API. Switcher,
SizeBox and Canvas are the unbound widget types, which Compose idioms cover, and UniformGrid,
which `LazyVerticalGrid` stopped using when it became lines of cells laid out by compose-raven
([Lazy grids: lines, cells, arrangements and spans](issues/archive/0346-lazy-grids-lines-cells-and-spans.md)).

### Partial bindings

- **CodeEditor**: its markers, undo and redo availability, the selection, scrolling to a line,
  zoom, the tab size, spaces for tabs, auto pairs and auto completion, and per-editor token colours
  (`SyntaxTheme`, over fork change 13) are bound
  ([Small widgets: CodeEditor extras](issues/archive/0230-small-widgets-codeeditor-extras.md)); the
  find bar, search and replace, folding, several cursors, the hover tooltip and completions that
  insert another text in [Coverage: CodeEditor](issues/archive/0417-coverage-codeeditor.md).
  Left unbound on purpose: the token at a position, the line count, a line and the length (the app
  has the text), `set_syntax` and `set_markdown` (`language` covers them), `is_completing`, and the
  theme's token colours. Spell checking (`spellCheck`, `spellLanguage`) in [Coverage: spell checking](issues/archive/0418-coverage-spell-checking.md).
- **TreeView, ListView**: item-level operations. `ListViewState.revealItem` covers scrolling a
  ListView row into view; `TreeViewState.revealItem` and controlled expansion, over Raven's new
  expand callback, are bound ([Lists at scale: TreeView expansion and revealItem](issues/archive/0238-lists-at-scale-treeview-expansion-and-revealitem.md)).
  The selected item is controlled state already; the item at a point and dragging items are built
  as [Drag and drop: TreeView and TileView](issues/archive/0326-drag-and-drop-treeview-and-tileview.md).
- **Textures**: SVG in memory (`decodeToSvgPainter`), bytes decoded on a worker
  (`rememberImagePainter`), a file decoded at once (`imageResource`) and animated images played
  under control in [Coverage: images and textures](issues/archive/0419-coverage-images-and-textures.md);
  a texture from a URL is left to the app, which fetches the bytes.

## After phase 5

The review's plan for phase 5 is done: the everyday-features batch, Table and TileView with lazy
virtualisation, localisation, touch and pen, Plot, and the specialist widgets with `studio`. What
is left waits for an app or sample that needs it, or for another phase:

- **Waiting for an app until 2026-12-07, now filed in [Ceiling](#ceiling)**: dragging out of the window and a drag's picture (`Rdrag_begin_external`,
  `Rdrag_set_image`); CodeEditor's find bar, folding, spell checking, several cursors, hover
  callback and completions; notifications with buttons; the clipboard's images and HTML; SVG and
  textures from memory or a URL; the raster map's RGBA tiles. The rest of the
  [phase 5 remaining fog](issues/maps/0287-compose-raven-phase-5-remaining-fog.md#not-yet-specified)
  (searching a large PDF incrementally, PDF thumbnails and a rotated view, writing links into a
  PDF, Raven's drawing over a native viewport, Lottie clip specs and markers) needs Raven changes
  first.
- **Raven 0.3.1** (upstream, merged into `compose-raven` on 2026-12-13): 180 new functions
  (182 added, `Rwindow_get_count` and `Rwindow_get_at` already the fork's) and 4 widget types.
  [Merge Raven 0.3.1 into compose-raven](issues/archive/0509-merge-raven-0-3-1-into-compose-raven.md)
  is done; then [TreeTable](issues/archive/0510-coverage-treetable.md) (31, done),
  [RichTextEditor](issues/archive/0511-coverage-richtexteditor.md) (46, done), [Mermaid](issues/archive/0512-coverage-mermaid.md) (25, done),
  [video and sound](issues/archive/0513-coverage-video-and-sound.md) (46, done), [date ranges](issues/archive/0514-coverage-date-ranges.md) (14, done)
  and [remembered windows and state](issues/archive/0515-coverage-remembered-windows-and-state.md) (15, done); the other 3
  (the C test API and the mobile headers) are never mapped.
- **Open tickets**: the maps ([The Map widget on Windows and Linux](issues/0141-map-widget-on-windows-and-linux.md),
  [Vector map: one tile source seam](issues/0315-vector-map-one-tile-source-seam.md),
  [Maps: tiles over HTTP](issues/0316-maps-http-tile-source.md)).
- **Phase 4, the release**: the jump list and `mingwX64` with the Windows target; GL contexts on
  Linux (and zero-copy OpenGL textures) with the Linux build.
- **No target yet**: the mobile headers (`raven_device.h`, `raven_host.h`, `raven_android.h`) and
  the mobile parts of `raven_window.h` (insets, the keyboard, the back key).

## Corrections to the review

- **SpinBox decimals and CodeEditor markers** were listed as unbound, but both were bound at
  `fdfca11` already: `SpinBox(decimals)` uses `Rspin_box_set_decimals`, and `CodeEditor`'s markers
  `Rtext_editor_clear_markers`.
- **The counts**: the review gave 347 of 1,160 and didn't record its script; it can't be
  reproduced. Counting every `R…(` in a header also counted functions a header only calls or
  mentions (`raven_test.h` took several of `raven_window.h`'s). [`tools/api-coverage.sh`](../tools/api-coverage.sh)
  counts `RAVEN_API` declarations instead, and gives 370 of 1,157 at `fdfca11`. The widget types,
  36 of 51, reproduce exactly.

## How this is measured

[`tools/api-coverage.sh`](../tools/api-coverage.sh) prints the totals, the table above without its
last column (sorted as it is), and the widget types; give it a commit to count that one instead of
the working tree. `-u raven_window.h` lists one header's unbound functions, for the table's last
column; `-g raven_window.h` only those not never mapped, the gaps a ticket takes on.

- **Never mapped**: [`tools/never-mapped.txt`](../tools/never-mapped.txt) lists them, by the
  categories of [Ceiling](#ceiling): a header there is all it declares that is unused. A function a
  coverage ticket writes off is added under its ticket; one that becomes used is named on stderr, to
  be taken out. **Adjusted** is used / (declared - never mapped).

- **Declared**: every function declared `RAVEN_API` (or `RAVEN_MCP_API`) in `include/raven/*.h`
  and `include/Raven.h`, under its header.
- **Used**: a declared name that appears as an identifier in compose-raven's main sources
  (`*/src/*Main/**/*.kt`), leaving out samples and spikes. A function counts as used when its name
  appears, so a binding that calls it in only one case still counts.
- **Widget types**: the `R_WIDGET_*` constants of `raven_widget.h` against those the main sources
  name, leaving out the `R_WIDGET_LAST_` sentinel.
- **Gaps checked by hand**: each row's functions are checked against the main sources when it
  changes.
