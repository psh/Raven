package raven.compose.foundation

import raven.compose.ui.graphics.Color
import raven.compose.ui.TableCellColor
import raven.cinterop.R_TABLE_SELECTION_NONE
import raven.cinterop.Rtable_set_selection_mode
import raven.cinterop.Rtable_end_edit
import androidx.compose.runtime.snapshots.SnapshotStateList
import raven.cinterop.Rtable_get_row_count
import raven.compose.ui.TableCellEdited
import raven.cinterop.Rtable_edit_cell
import raven.cinterop.Rtable_set_frozen_columns
import raven.cinterop.Rtable_set_column_editable
import raven.cinterop.Rtable_set_column_kind
import raven.cinterop.R_TABLE_COLUMN_PROGRESS
import raven.cinterop.R_TABLE_COLUMN_CHECK
import raven.cinterop.R_TABLE_COLUMN_TEXT
import raven.cinterop.RTableColumnKind
import raven.compose.ui.rememberErrorReporter
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.PointerEventListenerElement
import raven.compose.ui.input.pointer.PointerEvent
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.geometry.Offset
import raven.compose.ui.TableColumnResized
import raven.compose.ui.TableCellTooltip
import raven.compose.ui.bindRegistered
import raven.compose.ui.TableSelectionSetChanged
import raven.compose.ui.RavenNode
import raven.cinterop.Rtable_set_multi_select
import raven.cinterop.Rtable_get_column_width
import raven.cinterop.Rtable_get_column_count
import raven.cinterop.Rtable_get_row_at
import androidx.compose.runtime.Updater
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_TABLE
import raven.cinterop.Rid
import raven.cinterop.Rtable_add_column
import raven.cinterop.Rtable_clear_columns
import raven.cinterop.Rtable_get_sort_column
import raven.cinterop.Rtable_is_sort_descending
import raven.cinterop.Rtable_scroll_to_row
import raven.cinterop.Rtable_set_column_align
import raven.cinterop.Rtable_set_column_fill
import raven.cinterop.Rtable_set_column_header
import raven.cinterop.Rtable_set_column_sortable
import raven.cinterop.Rtable_set_column_width
import raven.cinterop.Rtable_set_grid_lines
import raven.cinterop.Rtable_set_header_visible
import raven.cinterop.Rtable_set_striped
import raven.cinterop.Rtable_sort
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.TableActivated
import raven.compose.ui.TableCellText
import raven.compose.ui.TableRows
import raven.compose.ui.TableSelected
import raven.compose.ui.TableSelection
import raven.compose.ui.TableSelectionChanged
import raven.compose.ui.TableSortChanged
import raven.compose.ui.TableSortOrder
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

private val TableWidget = WidgetDescriptor(
    "Table", R_WIDGET_TABLE, events = listOf(TableCellText, TableSelectionChanged, TableActivated, TableSortChanged, TableColumnResized, TableCellEdited),
)

// Raven has one selection callback: a table of several rows reports its whole selection instead.
private val MultiTableWidget = WidgetDescriptor(
    "Table", R_WIDGET_TABLE, events = listOf(TableCellText, TableSelectionSetChanged, TableActivated, TableSortChanged, TableColumnResized, TableCellEdited),
)

// A table nothing is selected in: no selection callback.
private val UnselectableTableWidget = WidgetDescriptor(
    "Table", R_WIDGET_TABLE, events = listOf(TableCellText, TableActivated, TableSortChanged, TableColumnResized, TableCellEdited),
)

/** A [Table]'s sort: by the column at [column], down when [descending]. The app sorts its items. */
@Immutable
public data class TableSort(val column: Int, val descending: Boolean = false)

/** The DSL of a [Table]'s columns, in order. */
public interface TableScope<T> {
    /**
     * A column headed [header], showing `text(item)` in each row: [width] wide, or sharing what is
     * left over in proportion to [fill] when it is above 0, its texts placed by [align]. The user
     * sorts by it with a click on its header unless it isn't [sortable]. The user edits its cells
     * in place when it is [editable] (the table's `onCellEdit` gets the text); [kind] draws them as
     * a check box ("1" or "0", toggled by the user when [editable]) or a progress bar (0..1 or "45%").
     */
    public fun column(
        header: String,
        width: Dp = 120.dp,
        fill: Float = 0f,
        align: Alignment.Horizontal = Alignment.Start,
        sortable: Boolean = true,
        editable: Boolean = false,
        kind: TableColumnKind = TableColumnKind.Text,
        text: (T) -> String,
    )
}

/** What Raven is told of a column; its text stays on the Kotlin side. */
internal data class TableColumnSpec(
    val header: String,
    val width: Float,
    val fill: Float,
    val align: Float,
    val sortable: Boolean,
    val editable: Boolean,
    val kind: TableColumnKind,
)

/** What a [Table] column's cells show: their text, a check box ("1" or "0"), or a progress bar (0..1, or "45%"). */
public enum class TableColumnKind(internal val raven: RTableColumnKind) {
    Text(R_TABLE_COLUMN_TEXT),
    Check(R_TABLE_COLUMN_CHECK),
    Progress(R_TABLE_COLUMN_PROGRESS),
}

internal class TableColumns<T> : TableScope<T> {
    val specs = ArrayList<TableColumnSpec>()
    val texts = ArrayList<(T) -> String>()

    override fun column(
        header: String,
        width: Dp,
        fill: Float,
        align: Alignment.Horizontal,
        sortable: Boolean,
        editable: Boolean,
        kind: TableColumnKind,
        text: (T) -> String,
    ) {
        val place = when (align) {
            Alignment.CenterHorizontally -> 0.5f
            Alignment.End -> 1f
            else -> 0f
        }
        specs += TableColumnSpec(header, width.value, fill, place, sortable, editable, kind)
        texts += text
    }
}

/**
 * Matches Raven's columns to the specs by place: what changed is set, and a different number of
 * columns makes them all again, keeping the sort. A width is set only when the app's changes, so a
 * column the user resized keeps its width until then.
 */
internal class TableColumnMirror {
    private var applied: List<TableColumnSpec> = emptyList()

    fun sync(table: Rid, specs: List<TableColumnSpec>) {
        if (specs.size != applied.size) {
            val sorted = Rtable_get_sort_column(table)
            val descending = Rtable_is_sort_descending(table)
            Rtable_clear_columns(table)
            for ((i, spec) in specs.withIndex()) {
                Rtable_add_column(table, spec.header, spec.width)
                Rtable_set_column_fill(table, i, spec.fill)
                Rtable_set_column_align(table, i, spec.align)
                Rtable_set_column_sortable(table, i, spec.sortable.toRaven())
                // The kind first: a check column is made editable, which the spec then sets.
                Rtable_set_column_kind(table, i, spec.kind.raven)
                Rtable_set_column_editable(table, i, spec.editable.toRaven())
            }
            if (sorted in specs.indices) Rtable_sort(table, sorted, descending)
        } else {
            for ((i, spec) in specs.withIndex()) {
                val before = applied[i]
                if (spec.header != before.header) Rtable_set_column_header(table, i, spec.header)
                if (spec.width != before.width) Rtable_set_column_width(table, i, spec.width)
                if (spec.fill != before.fill) Rtable_set_column_fill(table, i, spec.fill)
                if (spec.align != before.align) Rtable_set_column_align(table, i, spec.align)
                if (spec.sortable != before.sortable) Rtable_set_column_sortable(table, i, spec.sortable.toRaven())
                if (spec.kind != before.kind) Rtable_set_column_kind(table, i, spec.kind.raven)
                if (spec.kind != before.kind || spec.editable != before.editable) Rtable_set_column_editable(table, i, spec.editable.toRaven())
            }
        }
        applied = specs
    }
}

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

private val HeaderVisible = Property<Boolean> { widget, visible -> Rtable_set_header_visible(widget, visible.toRaven()) }
private val GridLines = Property<Boolean> { widget, visible -> Rtable_set_grid_lines(widget, visible.toRaven()) }
private val Striped = Property<Boolean> { widget, striped -> Rtable_set_striped(widget, striped.toRaven()) }

/**
 * Raven's sortable data grid, for text cells: a row for each of [items] and the columns [columns]
 * declares, `column("Name", width = 160.dp) { it.name }`. It is always virtual: only the cells
 * drawn are asked for, reading the latest [items] and columns, so 100,000 rows cost what ten do.
 *
 * - **Sorting is the app's**: a click on a header calls [onSortChange] (null when Raven turns
 *   sorting off), and the arrow shows the [sort] passed, so a sort the app doesn't take reverts. The
 *   app sorts [items] itself: the rows show them in the order given, and every index is an index
 *   of [items].
 * - **The selection** is [ListView]'s: the row at [selectedIndex], or none at -1, controlled, a
 *   choice the app doesn't take reverting. [onActivate] gets a row double-clicked, or Enter pressed
 *   on it.
 * - **Columns** are matched by place. The user resizes one by dragging its header's edge, and
 *   keeps that width until the app's `width` changes.
 * - **A cell's tooltip**: [cellTooltip] gives the text shown when the pointer rests on the cell at
 *   a row and column (a value cut short, in full), null for none; it is asked again each time the
 *   pointer moves to another cell. While it is set, it replaces a `Modifier.tooltip` on the table.
 * - **A cell's colour**: [cellColor] gives the colour of the text of the cell at a row and column
 *   (a verdict, a state), null for the theme's; asked for each cell drawn, so it should be quick.
 * - [state] reveals rows; [headerVisible], [gridLines] and [striped] are Raven's.
 */
@Composable
public fun <T> Table(
    items: List<T>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    sort: TableSort? = null,
    onSortChange: (TableSort?) -> Unit = {},
    state: TableState = rememberTableState(),
    onActivate: (Int) -> Unit = {},
    headerVisible: Boolean = true,
    gridLines: Boolean = false,
    striped: Boolean = false,
    contextMenu: ((rows: List<Int>) -> List<ContextMenuItem>)? = null,
    onCellEdit: ((row: Int, column: Int, text: String) -> Boolean)? = null,
    frozenColumns: Int = 0,
    cellTooltip: ((row: Int, column: Int) -> String?)? = null,
    cellColor: ((row: Int, column: Int) -> Color?)? = null,
    columns: TableScope<T>.() -> Unit,
) {
    require(selectedIndex in -1..items.lastIndex) { "selectedIndex $selectedIndex is not -1 or an index of the ${items.size} items" }
    val selection = if (selectedIndex >= 0) setOf(selectedIndex) else emptySet()
    TableImpl(
        items, selection, { rows -> onSelectedIndexChange(rows.firstOrNull() ?: -1) }, TableWidget, modifier, sort, onSortChange,
        state, onActivate, headerVisible, gridLines, striped, contextMenu, onCellEdit, frozenColumns, cellTooltip, cellColor, columns,
    ) {
        bind(selectedIndex, TableSelected)
        bind(onSelectedIndexChange, TableSelectionChanged)
    }
}

/**
 * A [Table] in which nothing is selected: a click or the keys select no row (Raven's selection mode
 * none), for a table that only shows. [onActivate] still gets a row double-clicked; the rest is as
 * for a table of one selected row.
 */
@Composable
public fun <T> Table(
    items: List<T>,
    modifier: Modifier = Modifier,
    sort: TableSort? = null,
    onSortChange: (TableSort?) -> Unit = {},
    state: TableState = rememberTableState(),
    onActivate: (Int) -> Unit = {},
    headerVisible: Boolean = true,
    gridLines: Boolean = false,
    striped: Boolean = false,
    contextMenu: ((rows: List<Int>) -> List<ContextMenuItem>)? = null,
    onCellEdit: ((row: Int, column: Int, text: String) -> Boolean)? = null,
    frozenColumns: Int = 0,
    cellTooltip: ((row: Int, column: Int) -> String?)? = null,
    cellColor: ((row: Int, column: Int) -> Color?)? = null,
    columns: TableScope<T>.() -> Unit,
) {
    TableImpl(
        items, emptySet(), {}, UnselectableTableWidget, modifier, sort, onSortChange,
        state, onActivate, headerVisible, gridLines, striped, contextMenu, onCellEdit, frozenColumns, cellTooltip, cellColor, columns,
    ) {}
}

/**
 * A [Table] whose user selects several rows, with Ctrl and Shift and select all: [selection] holds
 * them (indices of [items]), controlled, a change the app doesn't take reverting.
 */
@Composable
public fun <T> Table(
    items: List<T>,
    selection: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
    sort: TableSort? = null,
    onSortChange: (TableSort?) -> Unit = {},
    state: TableState = rememberTableState(),
    onActivate: (Int) -> Unit = {},
    headerVisible: Boolean = true,
    gridLines: Boolean = false,
    striped: Boolean = false,
    contextMenu: ((rows: List<Int>) -> List<ContextMenuItem>)? = null,
    onCellEdit: ((row: Int, column: Int, text: String) -> Boolean)? = null,
    frozenColumns: Int = 0,
    cellTooltip: ((row: Int, column: Int) -> String?)? = null,
    cellColor: ((row: Int, column: Int) -> Color?)? = null,
    columns: TableScope<T>.() -> Unit,
) {
    require(selection.all { it in items.indices }) { "the selection ${selection.filterNot { it in items.indices }} isn't of the ${items.size} items" }
    TableImpl(
        items, selection, onSelectionChange, MultiTableWidget, modifier, sort, onSortChange,
        state, onActivate, headerVisible, gridLines, striped, contextMenu, onCellEdit, frozenColumns, cellTooltip, cellColor, columns,
    ) {
        bind(selection, TableSelection)
        bind(onSelectionChange, TableSelectionSetChanged)
    }
}

@Composable
private fun <T> TableImpl(
    items: List<T>,
    selection: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
    descriptor: WidgetDescriptor,
    modifier: Modifier,
    sort: TableSort?,
    onSortChange: (TableSort?) -> Unit,
    state: TableState,
    onActivate: (Int) -> Unit,
    headerVisible: Boolean,
    gridLines: Boolean,
    striped: Boolean,
    contextMenu: ((rows: List<Int>) -> List<ContextMenuItem>)?,
    onCellEdit: ((row: Int, column: Int, text: String) -> Boolean)?,
    frozenColumns: Int,
    cellTooltip: ((row: Int, column: Int) -> String?)?,
    cellColor: ((row: Int, column: Int) -> Color?)?,
    columns: TableScope<T>.() -> Unit,
    bindSelection: Updater<RavenNode>.() -> Unit,
) {
    val declared = TableColumns<T>().apply(columns)
    val mirror = remember { TableColumnMirror() }
    val follower = remember { TableFollower() }
    val texts = declared.texts
    val cellText: (Int, Int) -> String = { row, column ->
        val item = items.getOrNull(row)
        if (item == null) "" else texts.getOrNull(column)?.invoke(item) ?: ""
    }
    // The widths the user set, kept by the state, over the columns' starting widths.
    val kept = state.columnWidths.takeIf { it.size == declared.specs.size }
    val specs = if (kept == null) declared.specs.toList() else declared.specs.mapIndexed { i, spec -> spec.copy(width = kept[i].value) }
    val reportError = rememberErrorReporter()
    val menu = remember(reportError) { ContextMenu(reportError) }
    DisposableEffect(menu) { onDispose { menu.discard() } }
    val latestSelection by rememberUpdatedState(selection)
    val latestChange by rememberUpdatedState(onSelectionChange)
    val opener = if (contextMenu == null) Modifier else Modifier.then(
        TableMenuElement(state) { row, window, x, y ->
            // A right-click on a row outside the selection selects it first; the menu is for the selection.
            val rows = when {
                row < 0 -> emptyList()
                row in latestSelection -> latestSelection.sorted()
                else -> listOf(row).also { latestChange(setOf(row)) }
            }
            menu.open(contextMenu(rows), window, x, y)
        },
    )
    RavenWidget(descriptor, modifier.then(opener), {
        bind(follower)
        set(state) { follower.state = it }
        // The columns first: the rows, the sort and the selection are of them.
        set(specs) { mirror.sync(widget, it) }
        bind(descriptor === MultiTableWidget, MultiSelect)
        bind(cellText, TableCellText)
        bind(rowsKey(items), TableRows)
        bind(sort?.let { it.column to it.descending } ?: (-1 to false), TableSortOrder)
        bindSelection()
        bind({ column: Int, descending: Boolean -> onSortChange(if (column < 0) null else TableSort(column, descending)) }, TableSortChanged)
        bind({ column: Int, width: Float -> state.resized(column, width) }, TableColumnResized)
        bind(onActivate, TableActivated)
        bind(headerVisible, HeaderVisible)
        bind(gridLines, GridLines)
        bind(striped, Striped)
        bind(onCellEdit, TableCellEdited)
        bind(frozenColumns, FrozenColumns)
        bindRegistered(cellTooltip, TableCellTooltip)
        bindRegistered(cellColor, TableCellColor)
        bind(descriptor === UnselectableTableWidget, NoSelection)
    })
}

private val FrozenColumns = Property<Int> { widget, count -> Rtable_set_frozen_columns(widget, count) }

/** Raven's selection mode none: no row can be selected. */
private val NoSelection = Property<Boolean> { widget, none ->
    if (none) Rtable_set_selection_mode(widget, R_TABLE_SELECTION_NONE)
}

private val MultiSelect = Property<Boolean> { widget, multiple -> Rtable_set_multi_select(widget, multiple.toRaven()) }

/** Opens a table's context menu on a click of the secondary button, with the row under it (-1 for none). */
private class TableMenuElement(
    val state: TableState,
    val open: (row: Int, window: Rid, x: Float, y: Float) -> Unit,
) : PointerEventListenerElement {
    override fun onPointerEvent(event: PointerEvent) {
        if (event.button != PointerButton.Secondary) return
        val change = event.changes[0]
        if (change.isConsumed) return
        if (event.type == PointerEventType.Release) {
            val row = state.rowAt(change.position) ?: -1
            open(row, event.window, event.windowPosition.x, event.windowPosition.y)
        }
        if (event.type == PointerEventType.Press || event.type == PointerEventType.Release) change.consume()
    }
}

/**
 * What an app can ask of a [Table]'s position: [revealRow]. Raven can't report the table's
 * position, so it isn't saved; on a state not attached to a table, [revealRow] does nothing.
 */
@Stable
public class TableState internal constructor(columnWidths: List<Dp> = emptyList()) {
    internal var table: Rid? = null

    /**
     * The columns' widths as the user left them, by dragging a header's edge: empty until the user
     * resizes one, and the columns' starting widths (`column(width)`) apply. Saved with the state.
     */
    public var columnWidths: List<Dp> by mutableStateOf(columnWidths)
        internal set

    /**
     * Opens the editor on the cell at [row] and [column], its text selected, as F2 does (the row
     * selected and scrolled into view), editable column or not; false when it couldn't.
     */
    public fun editCell(row: Int, column: Int): Boolean =
        table?.takeIf { Rwidget_is_valid(it) == R_TRUE }
            ?.takeIf { row in 0 until Rtable_get_row_count(it) && column in 0 until Rtable_get_column_count(it) }
            ?.let { Rtable_edit_cell(it, row, column) == R_TRUE } ?: false

    /**
     * Closes the cell editor [editCell] or the user opened: [commit] keeps its text, through
     * `onCellEdit`, and false forgets it. False when `onCellEdit` refused the text, and the editor
     * stays open; true otherwise, an editor open or not.
     */
    public fun endEdit(commit: Boolean = true): Boolean =
        table?.takeIf { Rwidget_is_valid(it) == R_TRUE }?.let { Rtable_end_edit(it, commit.toRaven()) == R_TRUE } ?: true

    /** The row at [position] in the table (a drop event's), scrolled as it is; null over the header or the empty space. */
    public fun rowAt(position: Offset): Int? =
        table?.takeIf { Rwidget_is_valid(it) == R_TRUE }?.let { Rtable_get_row_at(it, position.x, position.y) }?.takeIf { it >= 0 }

    /** The user dragged [column]'s edge to [width]: the widths of every column, kept. */
    internal fun resized(column: Int, width: Float) {
        val table = table ?: return
        val count = Rtable_get_column_count(table)
        columnWidths = List(count) { if (it == column) width.dp else Rtable_get_column_width(table, it).dp }
    }

    public companion object {
        /** Saves the widths the user set. */
        public val Saver: Saver<TableState, List<Float>> = Saver(
            save = { it.columnWidths.map { width -> width.value } },
            restore = { TableState(it.map { width -> width.dp }) },
        )
    }

    /** Scrolls just enough to show the row at [index] (`Rtable_scroll_to_row`). */
    public suspend fun revealRow(index: Int) {
        table?.takeIf { Rwidget_is_valid(it) == R_TRUE }?.let { Rtable_scroll_to_row(it, index) }
    }
}

/** A [TableState], saved and restored (the widths the user set) wherever saveable state is kept. */
@Composable
public fun rememberTableState(): TableState = rememberSaveable(saver = TableState.Saver) { TableState() }

/** Points a [TableState] at its table while the table's node holds it. */
private class TableFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: TableState? = null
        set(value) {
            if (value === field) return
            widget?.let { table ->
                if (field?.table == table) field?.table = null
                value?.attachTo(table)
            }
            field = value
        }

    private fun TableState.attachTo(table: Rid) {
        if (this.table != null && this.table != table) warnSecondScrollable("TableState") else this.table = table
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    override fun follow(widget: Rid) = Unit

    override fun detach(widget: Rid) {
        if (state?.table == widget) state?.table = null
        this.widget = null
    }
}

/**
 * What [TableRows] is bound to: a copy of a `SnapshotStateList` (changed in place, it is equal to
 * itself, and reading it registers the composition for its changes); any other list by identity and
 * size, so a list that reads its rows lazily (pages from a database) isn't read through to compare it.
 */
private fun rowsKey(items: List<*>): List<*> = if (items is SnapshotStateList<*>) items.toList() else RowsKey(items, items.size)

/** A list's identity and size, as a list of that size. */
private class RowsKey(private val items: List<*>, override val size: Int) : AbstractList<Any?>() {
    override fun get(index: Int): Any? = items[index]

    override fun equals(other: Any?): Boolean = other is RowsKey && other.items === items && other.size == size

    // (not the items': a List's hash reads every element)
    override fun hashCode(): Int = size
}
