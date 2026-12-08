---
status: closed
---

# Coverage: widget details

Fifty small setters and callbacks on widgets compose-raven already binds. None needs a new
widget, and most are a parameter or a state property in the shape the widget already has.
This is the biggest group the [ceiling count](../../api-coverage.md#ceiling) left, and it may split
once started (the pickers and Table are the largest parts).

50 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Date and time pickers (`DatePicker`, `TimePicker` in `DateTimePickers.kt`)

- `Rdate_picker_set_instant`: Shows the date an instant (seconds since 1970, UTC) has in the zone of the picker.
- `Rdate_picker_set_open`: Opens or closes the calendar.
- `Rdate_picker_set_time_zone`: The time zone of the date, for the instants below; NULL or "" (default): the zone of the system. TimeZone="..." in XML.
- `Rtime_picker_set_date`: The day of the time, for its zone (month 1 to 12); year 0: today (default). Date="YYYY-MM-DD" in XML.
- `Rtime_picker_set_instant`: Shows an instant (seconds since 1970, UTC) in the zone of the picker: its day and its time.
- `Rtime_picker_set_time_zone`: The time zone of the time ("America/New_York", see Rtimezone_is_valid); NULL or "" (default): the zone of the system. An unknown zone is refused. TimeZone="..." in XML.
- `Rtime_picker_set_time_zone_visible`: Writes the zone after the time ("EST", "CET", "UTC+3"). ShowTimeZone="true" in XML.

Proposed: A `timeZone: String?` parameter and an instant overload (`Instant`-free: seconds since 1970 as a `Double`, or kotlinx-datetime if it is already a dependency); `expanded` controlled state for the calendar, as `DropdownMenu` has.

## Table

- `Rtable_end_edit`: Closes the editor: `commit` R_TRUE keeps the text (through the cell edited callback), R_FALSE forgets it. @return R_FALSE when the text was refused (the editor then stays open), R_TRUE otherwise.
- `Rtable_select_all`: Multiple selection: selects every row (Ctrl/Cmd+A). Nothing in the other modes.
- `Rtable_select_range`: Selects (`selected` R_TRUE) or deselects the rows first..last, both included, keeping the others: multiple selection only (in single selection, selecting a range selects `last`).
- `Rtable_set_cell_checked`: Stored rows: writes "1" or "0" in the cell (no callback is called).
- `Rtable_set_cell_color_callback`
- `Rtable_set_cell_text_color`: Stored rows: a fixed text color; column -1 colors the row; cells override it. Alpha 0 restores the inherited/theme color. A color from the cell color callback wins over it.
- `Rtable_set_selection_mode`: Single (default), multiple or no selection (SelectionMode="Multiple" in XML). Going to single keeps the selected row, going to none clears the selection.

Proposed: A `selectionMode` parameter and a range in the selection state; `cellColor`/`cellTextColor` lambdas as `cellTooltip` is; checked cells through the cell content; `endEdit()` on its state.

## TileView

- `Rtile_view_set_icon_width`: Layout="Rows": width of the box the icon is drawn in (its height is the icon size), for icons that are not square; 0 = square (default). XML: IconWidth.
- `Rtile_view_set_section_folded`: Folds or unfolds a section (the toggled callback is not called).
- `Rtile_view_set_section_toggled_callback`: Called when the user folds or unfolds a section (`index`: the section).
- `Rtile_view_set_sections`: `count` sections, described by `callback`, all unfolded. Rtile_view_set_items removes them: give them after the tiles.

Proposed: Sections as a list of `(title, range)` with controlled folding, and an `iconWidth` parameter.

## Plot

- `Rplot_data_to_point`: Where a point of the data (R_PLOT_X, R_PLOT_Y) is in the widget, in logical units from its corner.
- `Rplot_point_to_data`: The data (R_PLOT_X, R_PLOT_Y) at a point of the widget, in logical units from its corner.
- `Rplot_set_axis_visible`: 1: shown, 0: hidden, -1: R_PLOT_X and R_PLOT_Y always, the second axes when something uses them (the default).

Proposed: `dataToPoint` and `pointToData` on the plot state, as the maps' `latLonToScreen`; axis visibility in the axis description.

## ComboBox, SpinBox, Carousel, label selection

- `Rcombo_box_set_editable`: R_TRUE: the combo box is a text field with its list: the user may type a text that is not one of the items (Editable="true"). The text is Rcombo_box_get_text; choosing an item puts its text there. A typed text equal to a.
- `Rcombo_box_set_open`: Opens (R_TRUE) or closes the list.
- `Rcombo_box_set_text_changed_callback`
- `Rspin_box_set_buttons`: Step buttons in the looks of Raven too: a down button at the left end and an up button at the right end, the value between them (XML `Buttons="True"`). A click steps once; holding a button repeats its step. The platform .
- `Rcarousel_next`: Glides to the next / previous page; nothing at the last / first one unless it loops.
- `Rcarousel_prev`
- `Rlabel_clear_selection`
- `Rlabel_select_all`: Selects the whole text of a selectable label.

Proposed: An editable `ComboBox` with `text` and `onTextChange`, its list's `expanded` state; `showButtons` on `SpinBox`; `next()`/`previous()` on the carousel's state; select all and clear on `SelectionContainer`'s state.

## Menus, lists and trees

- `Rmenu_item_set_shortcut_text`: Display-only shortcut hint; copied, never binds a key. Overrides the formatted shortcut without changing its binding. NULL restores the formatted shortcut; an empty string hides it. XML: ShortcutText.
- `Rmenu_set_title_color`: Title color in an in-window bar; alpha 0 restores the theme. Ignored by native macOS bars.
- `Rlist_view_set_item_color_callback`
- `Rtree_item_set_text_color`: Color of the text of the item; alpha 0 goes back to the theme.

Proposed: A shortcut text on a menu item that has no `KeyShortcut`; a per-item colour on list and tree items.

## NodeGraph, Timeline, BlockEditor, DiffView, ColorPicker

- `Rnode_graph_set_node_active_color`: Color of that ring (the success color of the theme by default).
- `Rnode_graph_set_node_style`: A property of the look of one node: "HeaderStyle" (Solid, Gradient, Stripe, Tint, None), "HeaderColor", "TitleColor", "Background", "BorderColor", "BorderWidth", "CornerRadius", "Glow", "Icon" (an image file shown before.
- `Rnode_graph_set_pin_style`: The same for one pin ("Shape", "Size", "Glow", "Color").
- `Rtimeline_set_item_style`: A property of the look of one clip, key or marker: "Style" (Solid, Gradient, Tint, Outline: clips), "Shape" (keys), or any property of its part ("Background", "BorderColor", "Glow", "CornerRadius", "Foreground" for its l.
- `Rtimeline_set_track_style`: A property of the look of a track: "ClipStyle" (Solid, Gradient, Tint, Outline), "KeyShape" (Diamond, Circle, Square...), "KeySize", "ClipRadius", "Background" (its lane), or a part and a property ("Clip.Glow", "Key.Bord.
- `Rblock_editor_set_block_deletable`: R_FALSE: the user cannot delete the block (the entry of a function). Not saved.
- `Rdiff_view_expand`: Shows the lines of a fold. @return R_FALSE when the row is not a fold.
- `Rdiff_view_scroll_to_row`
- `Rcolor_picker_set_previous_color`: The color shown next to the current one, to compare with what was there before: clicking it comes back to it. Rcolor_picker_set_color does not change it; a popup picker takes it when it opens.

Proposed: Styles by name as parameters of the nodes, pins, tracks and items; `deletable` on a block; `expand` and `scrollToRow` on the diff view's state; the colour picker's previous colour as a parameter.

## Layout, drawing and the PDF

- `Rbackground_blur_set_padding`: Space between the edge and the child.
- `Rborder_set_material`: What the border is made of. R_MATERIAL_GLASS turns it into a panel of glass tinted by its background color (the alpha of the color is the strength of the tint): floating tool bars, side bars, cards.
- `Rborder_set_padding`: Space between the outline and the child.
- `Rscroll_box_set_scroll_both`: R_TRUE also scrolls across the stacking direction when the content is too large.
- `Rsplitter_set_min_pane_size`
- `Rdraw_shadow`: Soft shadow or glow: a rounded rectangle blurred by `blur` logical units. Offset the rectangle for a drop shadow, or draw it under a shape for a glow. Nonpositive width, height or blur draws nothing. Uses the same primit.
- `Rshader_look_init`: White to white, no parameter, no texture, square corners, animated when the shader is.
- `Rpdf_document_print`: Prints a document written by the application.

Proposed: Each where its composable lives: a material and padding on the border's modifier, scrolling both ways at once, a splitter's minimum pane, `drawShadow` in `DrawScope`, printing a built PDF. `Rshader_look_init` is checked first: it may belong with the shader looks already bound.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-07, part by part, each grilled with Paul before it was built. 33 functions bound, 17
written off, and 7 more used that the ceiling had counted as not needed (`Rcombo_box_set_text`,
`_get_text`, `_is_open`, `Rdate_picker_is_open`, `Rtile_view_get_section_count`,
`_is_section_folded`, `Rtimezone_is_valid`). Raw coverage 994 to 1,034 (58%); of the usable API,
90%.

**Bound** (compose-raven-foundation, and the binding layer in compose-raven-ui):

- **Pickers**:
  - **TimePicker**: `timeZone: TimeZone?`, `showTimeZone` and `date`, the day the zone's name is
    on ("15:30 EDT" in July, "EST" in January). kotlinx-datetime's UTC is Raven's "UTC", and a
    zone Raven doesn't know (a fixed offset, "+03:00") fails with its name.
  - **DatePickerState**: `open()`, `close()` and `isOpen`. Raven reports no opening, so it is
    read, not observed.
- **Table**:
  - an overload with no selection (`R_TABLE_SELECTION_NONE`);
  - `cellColor`, over Raven's callback, as `cellTooltip`;
  - `TableState.endEdit(commit)`.
- **TileView**:
  - `sections: List<TileSection>`, each starting at an item's key, so sections follow the items;
  - `foldedSections` with `onFoldedSectionsChange`, controlled: a fold the app doesn't take is
    undone, and folds are given again after the tiles, which unfold them;
  - `iconWidth`.
- **Plot**: `PlotState.dataToPoint` and `pointToData`, null before the plot is shown;
  `PlotAxis.visible`, where null is Raven's default.
- **ComboBox**:
  - **Editable overload**: `ComboBox(items, text, onTextChange)`, controlled. Raven calls both
    callbacks for a typed text equal to an item (the choice, then the text), and the text is
    reported once. The test shows it twice without that.
  - **ComboBoxState**: `open()`, `close()` and `isOpen`.
- **SpinBox**: `showButtons`.
- **Pager**: `animateScrollToNextPage()` and `animateScrollToPreviousPage()`, round a looping
  pager.
- **Menus**: `shortcutText` on `Item` and `CheckboxItem`; `titleColor` on a bar's `Menu`, which
  native macOS bars ignore.
- **ListView, TreeView**: `itemColor`, over Raven's callback for the list and a colour per item for
  the tree, as its icons are.
- **NodeGraph, Timeline**:
  - **Styles**: `style: Map<String, String>` on nodes, pins, tracks, clips, keys and markers, by
    Raven's property names. A property Raven refuses is reported by Raven, naming it, and one
    taken out goes back to the default ("").
  - **The active ring**: `GraphNode.activeColor`. Raven can't go back to its default ring, so an
    unspecified colour sets the theme's success colour, which is Raven's default.
- **The rest**:
  - **BlockEditor**: `undeletable: Set<Int>`, by `Block.id`, set again with each program, since
    Raven doesn't save it.
  - **ColorPicker**: `previousColor`, set only when the app's changes; unspecified leaves Raven's
    own.
  - **Splitters**: `minPaneSize` (24 by default, Raven's).
  - **DrawScope**: `drawShadow`.

**Written off**, each counted in [Ceiling](../../api-coverage.md#ceiling):

- **The pickers' instants and the date picker's zone** (`Rdate_picker_set_instant`,
  `_set_time_zone`, `Rtime_picker_set_instant`): kotlinx-datetime converts an instant to a date
  or time in a zone.
- **Table**: `select_all` and `select_range` (the `Set` is the selection); `set_cell_checked` and
  `set_cell_text_color` (stored rows only; compose-raven's are virtual).
- **Label selection** (`Rlabel_select_all`, `_clear_selection`): Compose's `SelectionContainer`
  has no such API, and the user's keys do it.
- **DiffView** (`expand`, `scroll_to_row`): Raven's display rows, which the app hasn't; it
  navigates by change.
- **Layout**:
  - **Padding** (`Rborder_set_padding`, `Rbackground_blur_set_padding`): `Modifier.padding` on the
    content.
  - **Scrolling both ways** (`Rscroll_box_set_scroll_both`): `verticalScroll` with
    `horizontalScroll`.
  - **`Rborder_set_material`**: it only calls `Rwidget_set_material`, which `Modifier.material`
    binds, on a `Surface` too. It was settled as a `Surface(material)` parameter, then written off
    when building showed it would duplicate the modifier.
- **The rest**:
  - **`Rshader_look_init`**: the binding fills the look itself.
  - **`Rpdf_document_print`**: `buildPdf`'s bytes print through `Rpdf_print`.

**Tests**:

- **New tests**:
  - **Pickers** (`DateTimePickersTest`): 4.
  - **Table** (`TableExtrasTest`): 3. The cell colour is checked as asked for, since Raven has no
    getter for it.
  - **TileView** (`TileViewTest`): 1, with folds from a click on a header.
  - **`WidgetDetailsTest`**: 8, for the rest.
  - **`BlockEditorTest`**: 1.
- **Where Raven has no getter**: menus and trees go through `menuCalls` and `treeCalls`, which a
  test replaces to see the calls. A hidden axis is seen by its effect on `dataToPoint`, and a
  refused style by Raven's error. ColorPicker's previous colour, a splitter's minimum and
  `drawShadow` are checked only to run without error.
- **Suites**: compose-raven-foundation 576, ui 158, test 16, xml 77 and map 18, all passing.
