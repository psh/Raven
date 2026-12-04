# Raven API coverage

How much of Raven's C API compose-raven binds, what it leaves out on purpose, and the gaps an app
would notice, each with its ticket or its place on the [roadmap](roadmap.md). It began as a review
on 2026-11-14 at `fdfca11`; this file replaces it and is kept in step with the work.

**Keeping it in step**: when a ticket that binds Raven API closes, mark its row here in the same
change, and rerun [`tools/api-coverage.sh`](../tools/api-coverage.sh) to refresh the numbers and
the table. A gap found later gets a row and a ticket, or a line on the roadmap.

*Last updated 2026-12-03, after Raven: table cell tooltips (0413, `Rtable_set_cell_tooltip_callback`); before it, 2026-12-02, after the navigation modules (0408 to 0411, which call no Raven function), with the rows of `raven_widget.h`, `raven_shell.h` and `raven_touch.h`, the widget types (UniformGrid no longer bound) and the localisation and touch areas brought up to date.*

## Summary

| | 2026-11-14 (`fdfca11`) | Now |
|---|---:|---:|
| Functions used | 370 of 1,157 (31%) | 993 of 1,765 (56%) |
| Widget types bound | 36 of 51 | 54 of 58 |

compose-raven covers everything the ported samples need, but not all of Raven. About 350 of the
functions it doesn't call are deliberately unnecessary in a Compose binding. Of the everyday
features the review found missing, all seven are now bound. Raven grew 65 functions on the fork,
most of them in the UI driver (`raven_driver.h`) and the MCP library (`raven_mcp.h`), which
compose-raven binds almost whole; the map widget was added and bound too.

Merging upstream's `main` (2026-11-26) added 478 functions and 6 widget types that compose-raven
doesn't bind yet, so the percentage fell while what is bound stayed the same. Most of them are new
widgets (MapView, Chart, PdfView, Carousel, SystemWebView, DiffView), the C testing API
(`raven_testing.h`), Raven Script (`raven_script.h`), and the services of mobile devices
(`raven_device.h`, `raven_host.h`).

## Coverage by header

The raw percentages understate coverage: Compose holds state itself, so it rarely needs Raven's
getters, and whole headers (XML, host embedding, Emscripten) have no place in a Compose binding.

| Header | Used | Declared | Coverage | Main reason for the rest |
|---|---:|---:|---:|---|
| `raven_controls.h` | 383 | 599 | 64% | the raster map's pixels given as RGBA (`set_tile`, PNG and JPEG bytes stand for it); both maps' `clear_tiles`, `clear_markers` (the list of markers stands for it), tile states and getters, and the vector map's `set_tile_zoom_range` (the source's zooms stand for it); the web view's native handle; a PDF document saved to a file (`buildPdf`'s bytes stand for it) and fonts added from a file; the chart's `push_value` (a new array stands for it) and hovered item; the toast's `get_count`, `get_text` and replace mode (`showSnackbar` stands for them); the Table's cell colours; the tile view's sections and its drags out of the window; the pickers' time zones and instants; getters |
| `raven_tools.h` | 155 | 232 | 67% | the block editor's blocks made, attached and moved one by one (the saved program stands for them), undeletable blocks and the getters; the timeline's track and item styles by name and the getters; NodeGraph's node and pin styles by name, user data, `get_tag_at` (no click on a tag to report) and the getters; the diff view's rows, folds and scrolling to a row |
| `raven_window.h` | 52 | 110 | 47% | window themes, shortcuts, the inspector, mobile insets and keyboard, getters |
| `raven_text_editor.h` | 40 | 94 | 43% | find bar, folding, spell checking, several cursors, search, the language server; the token at a position, lines and length, `set_syntax`, `set_markdown`, `is_completing` (not needed) |
| `raven_core.h` | 40 | 85 | 47% | allocator and memory, async tasks, vsync, actions with parameters |
| `raven_widget.h` | 59 | 85 | 69% | getters, style classes, free-form slots, drop targets on widgets; `Rwidget_release_pointer` and `Rwidget_has_pointer_capture` (a gesture's capture ends with the release) |
| `raven_xml.h` | 15 | 64 | 23% | the XML loader, replaced by the composition; `compose-raven-xml` reads documents with Raven's parser |
| `raven_layout.h` | 39 | 65 | 60% | Switcher, SizeBox, Spacer (Compose idioms) |
| `raven_shell.h` | 39 | 60 | 65% | the jump list (with the Windows target), the tray's title and position, parts of the header bar and dock area; floating panels built in [Docking: floating panels](issues/archive/0356-docking-floating-panels.md): only the float window's flags and content are left |
| `raven_dialogs.h` | 32 | 49 | 65% | notifications with buttons, tags, icons and callbacks (`Rnotification_show_desc`) |
| `raven_resources.h` | 18 | 36 | 50% | SVG, async and URL textures, animated images, text measuring |
| `raven_locale.h` | 9 | 33 | 27% | keyed widgets, dates, numbers and time zones (Kotlin formats them) |
| `raven_testing.h` | 0 | 31 | 0% | C UI tests (the Kotlin harness replaces them) |
| `raven_style.h` | 17 | 29 | 59% | per-style theme overrides, wallpaper |
| `raven_accessibility.h` | 18 | 24 | 75% | colour filters, getters |
| `raven_touch.h` | 6 | 25 | 24% | the touch and pen callbacks and settings (fingers and the pen reach Compose as typed `REvent`s); used: the gesture callback (`transformable`), the long press, and the test injection |
| `raven_draw.h` | 20 | 25 | 80% | springs |
| `raven_host.h` | 0 | 16 | 0% | host embedding and device services for embedders (not needed) |
| `raven_device.h` | 0 | 15 | 0% | permissions, pickers, camera, haptics, sharing (mobile) |
| `raven_driver.h` | 13 | 14 | 93% | |
| `raven_shader.h` | 6 | 14 | 43% | getters, effect lookup |
| `raven_vulkan.h` | 11 | 14 | 79% | getters |
| `raven_mcp.h` | 13 | 13 | 100% | |
| `raven_script.h` | 0 | 12 | 0% | Raven Script, for XML documents (not needed) |
| `raven_viewport.h` | 8 | 9 | 89% | |
| `raven_emscripten.h` | 0 | 8 | 0% | web build (not needed) |
| `raven_backend.h` | 0 | 3 | 0% | backend registration (not needed) |
| `raven_android.h` | 0 | 1 | 0% | Android app glue (not needed) |
| **Total** | **638** | **1,708** | **37%** | |

## Not needed by design

About 350 functions have no use in a Compose binding, and leaving them unbound is correct:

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
- **The C testing API** (`raven_testing.h`, 30): compose-raven's tests drive the UI through its
  Kotlin harness and the UI driver instead.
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

### Widgets with no composable

| Widget | Functions | Note | Status |
|---|---:|---|---|
| NodeGraph | 87 | specialist (`studio`) | built: [Specialist widgets: NodeGraph, the composable](issues/archive/0281-specialist-widgets-nodegraph-the-composable.md) and [Specialist widgets: NodeGraph extras](issues/archive/0282-specialist-widgets-nodegraph-extras.md), shown in [samples/studio](issues/archive/0284-samples-studio.md); node styles by name, user data, `get_*_at` and the getters left out; the view observed (`NodeGraphState.view`, over `Rnode_graph_set_view_changed_callback`) built in [NodeGraph: view observed](issues/archive/0400-nodegraph-view-observed.md) |
| Timeline | 59 | specialist (`studio`) | built: [Specialist widgets: Timeline, the composable](issues/archive/0283-specialist-widgets-timeline-the-composable.md), shown in [samples/studio](issues/archive/0284-samples-studio.md); track and item styles by name and the getters left out |
| Table | 59 | sortable data grid; the one apps reach for first. With lazy virtualisation | built: [Lists at scale: Table](issues/archive/0235-lists-at-scale-table.md); several rows, a context menu, the row at a point and widths kept built in [Table: several rows, a context menu and column widths](issues/archive/0352-table-several-rows-a-context-menu-and-column-widths.md); editing, check and progress columns and frozen columns built in [Table: editing, column kinds and frozen columns](issues/archive/0353-table-editing-column-kinds-and-frozen-columns.md); cell tooltips built in [Raven: table cell tooltips](issues/archive/0413-raven-table-cell-tooltips.md) |
| Plot | 55 | charts; `examples/plot`. Needs a design decision first | built: [Charts: Plot and PlotState](issues/archive/0259-charts-plot-and-plotstate.md), shown in [samples/plot](issues/archive/0260-samples-plot.md); appending points, max points and series toggles built in [Plot: PlotSeriesData and controlled series visibility](issues/archive/0384-plot-plotseriesdata-and-controlled-series-visibility.md) (the toggled callback already Raven's); the mouse position left out |
| Chart | 48 | dashboard charts: pie, donut, gauge, heatmap, sparkline. With Plot's design decision | built: [Charts: PieChart, Gauge, Heatmap and Sparkline](issues/archive/0261-charts-piechart-gauge-heatmap-and-sparkline.md), shown in [samples/charts](issues/archive/0262-samples-charts.md); `push_value`, `clear` and the hovered item left out, as are the getters |
| PdfView | 44 | PDF pages shown (PDFium at run time) and PDF documents written | built: [Documents: PdfView](issues/archive/0265-documents-pdfview.md), with the zoom callback of [Raven: PDF view zoom callback](issues/archive/0263-raven-pdf-view-zoom-callback.md); `Rpdf_is_available` is read only by the tests (the status says it); written and printed: [Printing and PDF documents: buildPdf and printPdf](issues/archive/0279-printing-and-pdf-documents-buildpdf-and-printpdf.md), shown in [samples/pdf](issues/archive/0280-samples-pdf.md); find built in [PdfView: find](issues/archive/0387-pdfview-find.md); links, the outline, page labels and metadata built in [PdfView: links, outline, page labels and metadata](issues/archive/0390-pdfview-links-outline-page-labels-and-metadata.md); a print's result (`PrintResult`, over `Rpdf_print_get_last_result`) built in [Printing: PrintResult](issues/archive/0403-printing-printresult.md) |
| BlockEditor | 36 | specialist, no example | built: [Specialist widgets: BlockEditor, the composable](issues/archive/0285-specialist-widgets-blockeditor-the-composable.md), shown in [samples/blocks](issues/archive/0286-samples-blocks.md); the blocks made, attached and moved one by one, undeletable blocks and the getters left out |
| MapView | 34 | raster slippy-map tiles with markers; compose-raven's vector map is `VectorMapView` ([Maps: VectorMapView](issues/archive/0273-maps-vectormapview.md)), which has the same flights, markers, coordinates and file tiles since [Vector map: features from upstream's MapView](issues/archive/0271-vector-map-features-from-upstreams-mapview.md) | built: [Maps: MapView over upstream's raster map](issues/archive/0274-maps-mapview-over-upstreams-raster-map.md), shown in [samples/map](issues/archive/0275-samples-map.md); `set_tile` (RGBA pixels), `clear_tiles`, the tile states and the getters left out |
| DiffView | 32 | two texts or a patch compared | built: [Documents: DiffView](issues/archive/0266-documents-diffview.md), shown in [samples/diff-view](issues/archive/0267-samples-diff-view.md); its rows (`get_row`, `get_row_text`, `expand`, the first visible row, `scroll_to_row`) and `get_change` left out, as are the getters |
| TileView | 29 | virtualised grid of items. With lazy virtualisation | built: [Lists at scale: TileView](issues/archive/0236-lists-at-scale-tileview.md); sections left out; drags and `get_item_at` built in [Drag and drop: TreeView and TileView](issues/archive/0326-drag-and-drop-treeview-and-tileview.md) |
| SystemWebView | 19 | the system's web engine in a view | built: [The web: WebView and WebViewState](issues/archive/0269-the-web-webview-and-webviewstate.md), shown in [samples/web-view](issues/archive/0270-samples-web-view.md); the native handle, calls with replies, navigation interception and drawing over the view built in [WebView: bridge, onNavigate and nativeHandle](issues/archive/0397-webview-bridge-onnavigate-and-nativehandle.md), over changes 34 to 36 |
| Carousel | 17 | pages swiped one at a time | built: [Overlays and pagers: HorizontalPager and VerticalPager](issues/archive/0253-overlays-and-pagers-horizontalpager-and-verticalpager.md); lazy pages built in [Pagers: lazy pages](issues/archive/0345-pagers-lazy-pages.md) |
| TimePicker | 15 | | built: [Small widgets: DatePicker and TimePicker](issues/archive/0227-small-widgets-datepicker-and-timepicker.md) |
| DatePicker | 13 | | built: [Small widgets: DatePicker and TimePicker](issues/archive/0227-small-widgets-datepicker-and-timepicker.md) |
| Toast | 13 | transient messages | built: [Overlays and pagers: SnackbarHost](issues/archive/0257-overlays-and-pagers-snackbarhost.md), over Raven change 15 |
| Rating | 8 | | built: [Small widgets: Rating, Pagination, Breadcrumb and VerticalSlider](issues/archive/0228-small-widgets-rating-pagination-breadcrumb-and-verticalslider.md) |
| Pagination | 6 | | built: [Small widgets: Rating, Pagination, Breadcrumb and VerticalSlider](issues/archive/0228-small-widgets-rating-pagination-breadcrumb-and-verticalslider.md) |
| Breadcrumb | 6 | | built: [Small widgets: Rating, Pagination, Breadcrumb and VerticalSlider](issues/archive/0228-small-widgets-rating-pagination-breadcrumb-and-verticalslider.md) |

Every widget here is designed, and those marked built have their composable now: seven by the [compose-raven phase 5 spec](issues/maps/0204-compose-raven-phase-5-spec.md)
map and the rest by [compose-raven phase 5 widgets](issues/maps/0241-compose-raven-phase-5-widgets.md);
each waits on its implementation ticket.

NodeGraph, Timeline and BlockEditor alone are 182 functions, about 11% of Raven's API. Switcher,
SizeBox and Canvas are the other unbound widget types, which Compose idioms cover, and UniformGrid,
which `LazyVerticalGrid` stopped using when it became lines of cells laid out by compose-raven
([Lazy grids: lines, cells, arrangements and spans](issues/archive/0346-lazy-grids-lines-cells-arrangements-and-spans.md)).

### Partial bindings

- **CodeEditor**: its markers, undo and redo availability, the selection, scrolling to a line,
  zoom, the tab size, spaces for tabs, auto pairs and auto completion, and per-editor token colours
  (`SyntaxTheme`, over fork change 13) are bound
  ([Small widgets: CodeEditor extras](issues/archive/0230-small-widgets-codeeditor-extras.md)).
  Left unbound on purpose: the token at a position, the line count, a line and the length (the app
  has the text), `set_syntax` and `set_markdown` (`language` covers them) and `is_completing`.
  Not yet bound: the find bar, folding, spell checking, several cursors, search and replace, and
  the language server.
- **TreeView, ListView**: item-level operations. `ListViewState.revealItem` covers scrolling a
  ListView row into view; `TreeViewState.revealItem` and controlled expansion, over Raven's new
  expand callback, are bound ([Lists at scale: TreeView expansion and revealItem](issues/archive/0238-lists-at-scale-treeview-expansion-and-revealitem.md)).
  The selected item is controlled state already; the item at a point and dragging items are built
  as [Drag and drop: TreeView and TileView](issues/archive/0326-drag-and-drop-treeview-and-tileview.md).
- **Textures**: no SVG data in memory or async loading from bytes (`Rtexture_create_from_svg`,
  `_create_async`); `painterResource` reads SVG files, and `Icon` draws them as masks.

## What this means for phase 5

The roadmap's phase 5 list is mostly structural: custom `Layout {}`, lazy virtualisation, popups
and gestures. This review adds:

1. **The everyday-features batch**: done, all seven (above).
2. **Table and TileView**, designed together with lazy virtualisation, since both depend on it.
3. **Decide first**: localisation with right-to-left, touch and pen, and Plot each need a design
   decision (scope, API shape) before they become tickets.
4. **Keep in the fog**: NodeGraph, Timeline, BlockEditor and the `studio` and `browser` samples
   that need them.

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
last column, and the widget types; give it a commit to count that one instead of the working tree.
`-u raven_window.h` lists one header's unbound functions, for the table's last column.

- **Declared**: every function declared `RAVEN_API` (or `RAVEN_MCP_API`) in `include/raven/*.h`
  and `include/Raven.h`, under its header.
- **Used**: a declared name that appears as an identifier in compose-raven's main sources
  (`*/src/*Main/**/*.kt`), leaving out samples and spikes. A function counts as used when its name
  appears, so a binding that calls it in only one case still counts.
- **Widget types**: the `R_WIDGET_*` constants of `raven_widget.h` against those the main sources
  name, leaving out the `R_WIDGET_LAST_` sentinel.
- **Gaps checked by hand**: each row's functions are checked against the main sources when it
  changes.
