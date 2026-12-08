package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_LEFT_CTRL
import raven.cinterop.R_KEY_LEFT_SHIFT
import raven.cinterop.R_METRIC_ROW_HEIGHT
import raven.cinterop.R_MOD_CTRL
import raven.cinterop.R_MOD_SHIFT
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rtable_get_column_width
import raven.cinterop.Rtable_get_selection_count
import raven.cinterop.Rtheme_get_metric
import raven.cinterop.Rwidget_get_tooltip
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.rightClick
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import raven.compose.ui.input.key.Key
import raven.compose.ui.graphics.Color
import raven.cinterop.Rwindow_inject_text
import raven.cinterop.Rwidget_invalidate
import raven.cinterop.Rtable_is_editing
import raven.cinterop.Rtable_get_selection_mode
import raven.cinterop.R_TABLE_SELECTION_NONE
import androidx.compose.runtime.mutableStateListOf
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.cinterop.toKString

/** Table's several rows, context menu, row at a point, the widths the user sets and cell tooltips. */
class TableExtrasTest {
    private val items = (0 until 10).map { "row $it" }

    private val rowHeight get() = Rtheme_get_metric(R_METRIC_ROW_HEIGHT)

    /** The middle of [row] in the table, below its header. */
    private fun rowPoint(row: Int) = Offset(1f + 40f, 1f + rowHeight + 4f + rowHeight * row + rowHeight / 2)

    private fun RavenTestScope.clickRow(row: Int, modifiers: UInt = 0u) {
        val table = onNodeWithTag("table").fetchWidget()
        val rect = widgetRect(table)
        val window = Rwidget_get_window(table)
        val key = if (modifiers == R_MOD_SHIFT.toUInt()) R_KEY_LEFT_SHIFT else R_KEY_LEFT_CTRL
        if (modifiers != 0u) Rwindow_inject_key(window, key, R_TRUE, modifiers)
        val p = rowPoint(row)
        Rwindow_inject_mouse_move(window, rect.x + p.x, rect.y + p.y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        if (modifiers != 0u) Rwindow_inject_key(window, key, R_FALSE, 0u)
        waitForIdle()
    }

    @Test
    fun severalRowsAreSelectedAndARefusalReverts() = runRavenTest {
        var selection by mutableStateOf(setOf<Int>())
        var refuse = false
        setContent {
            Table(items, selection, { if (!refuse) selection = it }, Modifier.size(200.dp, 300.dp).testTag("table")) {
                column("Name") { it }
            }
        }
        clickRow(1)
        clickRow(4, R_MOD_SHIFT.toUInt())
        assertEquals(setOf(1, 2, 3, 4), selection)
        clickRow(2, R_MOD_CTRL.toUInt())
        assertEquals(setOf(1, 3, 4), selection)
        refuse = true
        clickRow(7)
        assertEquals(setOf(1, 3, 4), selection)
        assertEquals(3, Rtable_get_selection_count(onNodeWithTag("table").fetchWidget()), "Raven's selection put back")
        refuse = false
        selection = setOf(0, 9)
        waitForIdle()
        assertEquals(2, Rtable_get_selection_count(onNodeWithTag("table").fetchWidget()))
    }

    @Test
    fun aContextMenuIsForTheSelectionOrTheRowClicked() = runRavenTest {
        var selection by mutableStateOf(setOf(1, 2))
        val asked = mutableListOf<List<Int>>()
        var chosen = false
        setContent {
            Table(
                items, selection, { selection = it }, Modifier.size(200.dp, 300.dp).testTag("table"),
                contextMenu = { rows -> asked += rows; listOf(ContextMenuItem("Delete") { chosen = true }) },
            ) { column("Name") { it } }
        }
        onNodeWithTag("table").performMouseInput { rightClick(rowPoint(2)) }
        assertEquals(listOf(1, 2), asked.last(), "a row in the selection: the selection's menu")
        clickOpenMenuItem("Delete")
        assertEquals(true, chosen)
        onNodeWithTag("table").performMouseInput { rightClick(rowPoint(5)) }
        waitForIdle()
        assertEquals(listOf(5), asked.last(), "a row outside it: selected first")
        assertEquals(setOf(5), selection)
    }

    @Test
    fun rowAtGivesTheRowUnderAPoint() = runRavenTest {
        val state = TableState()
        setContent {
            Table(items, -1, {}, Modifier.size(200.dp, 300.dp).testTag("table"), state = state) { column("Name") { it } }
        }
        assertEquals(3, state.rowAt(rowPoint(3)))
        assertNull(state.rowAt(Offset(40f, 4f)), "the header")
        assertNull(state.rowAt(rowPoint(12)), "the empty space")
    }

    @Test
    fun widthsTheUserSetsAreKeptAndSaved() = runRavenTest {
        var shown by mutableStateOf(true)
        var state: TableState? = null
        setContent {
            val holder = rememberSaveableStateHolder()
            if (shown) {
                holder.SaveableStateProvider("page") {
                    val tableState = rememberTableState().also { state = it }
                    Table(items, -1, {}, Modifier.size(300.dp, 200.dp).testTag("table"), state = tableState) {
                        column("Name", width = 100.dp) { it }
                        column("Size", width = 80.dp) { it }
                    }
                }
            }
        }
        assertEquals(emptyList(), state!!.columnWidths)
        val table = onNodeWithTag("table").fetchWidget()
        val rect = widgetRect(table)
        val window = Rwidget_get_window(table)
        val edge = 1f + 100f
        val middle = 1f + (rowHeight + 4f) / 2
        Rwindow_inject_mouse_move(window, rect.x + edge, rect.y + middle)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_move(window, rect.x + edge + 40f, rect.y + middle)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertEquals(listOf(140.dp, 80.dp), state!!.columnWidths)
        shown = false
        waitForIdle()
        shown = true
        waitForIdle()
        assertEquals(listOf(140.dp, 80.dp), state!!.columnWidths, "restored")
        assertEquals(140f, Rtable_get_column_width(onNodeWithTag("table").fetchWidget(), 0), "and applied to the new table")
    }

    @Test
    fun aCellsTooltipIsAskedForTheCellUnderThePointer() = runRavenTest {
        var asked = 0
        var tooltips by mutableStateOf(true)
        setContent {
            Table(
                items, -1, {}, Modifier.size(300.dp, 200.dp).testTag("table"),
                cellTooltip = if (!tooltips) null else { row, column ->
                    asked++
                    if (column == 0) "all of ${items[row]}" else null
                },
            ) {
                column("Name", width = 100.dp) { it }
                column("Size", width = 80.dp) { it }
            }
        }
        val table = onNodeWithTag("table").fetchWidget()
        val rect = widgetRect(table)
        val window = Rwidget_get_window(table)
        fun moveTo(p: Offset): String {
            Rwindow_inject_mouse_move(window, rect.x + p.x, rect.y + p.y)
            waitForIdle()
            return Rwidget_get_tooltip(table)?.toKString() ?: ""
        }
        assertEquals("", moveTo(Offset(40f, 4f)), "the header")
        assertEquals(0, asked)
        assertEquals("all of row 2", moveTo(rowPoint(2)))
        assertEquals("all of row 2", moveTo(rowPoint(2) + Offset(3f, 1f)), "the same cell")
        assertEquals(1, asked, "asked once for a cell")
        assertEquals("", moveTo(rowPoint(2) + Offset(100f, 0f)), "the second column has none")
        assertEquals("all of row 4", moveTo(rowPoint(4)))
        tooltips = false
        waitForIdle()
        assertEquals("", Rwidget_get_tooltip(table)?.toKString() ?: "", "no handler: the tooltip goes")
        val before = asked
        moveTo(rowPoint(5))
        assertEquals(before, asked, "and Raven's callback with it")
    }

    @Test
    fun aCellsColourIsAskedForAsItIsDrawn() = runRavenTest {
        val items = List(5) { "row $it" }
        val asked = mutableSetOf<Pair<Int, Int>>()
        var colours by mutableStateOf(true)
        setContent {
            Table(
                items, -1, {}, Modifier.size(400.dp, 200.dp).testTag("table"),
                cellColor = if (!colours) null else { row, column ->
                    asked += row to column
                    if (row == 1) Color.Red else null
                },
            ) {
                column("Name", width = 100.dp) { it }
                column("Size", width = 80.dp) { it }
            }
        }
        assertTrue(0 to 0 in asked && 4 to 1 in asked, "every cell drawn: $asked")
        colours = false
        waitForIdle()
        asked.clear()
        Rwidget_invalidate(onNodeWithTag("table").fetchWidget())
        waitForIdle()
        assertEquals(emptySet(), asked, "no callback once cellColor is null")
    }

    @Test
    fun aTableWithoutASelectionSelectsNothing() = runRavenTest {
        val activated = mutableListOf<Int>()
        setContent {
            Table(List(5) { "row $it" }, Modifier.size(400.dp, 200.dp).testTag("table"), onActivate = { activated += it }) {
                column("Name", width = 100.dp) { it }
            }
        }
        val table = onNodeWithTag("table").fetchWidget()
        assertEquals(R_TABLE_SELECTION_NONE, Rtable_get_selection_mode(table))
        clickRow(2)
        pressKey(Key.DirectionDown)
        assertEquals(0, Rtable_get_selection_count(table))
    }

    @Test
    fun anEditIsEndedFromTheState() = runRavenTest {
        val names = mutableStateListOf("Write", "Test")
        val state = TableState()
        setContent {
            Table(
                names, -1, {}, Modifier.size(400.dp, 200.dp).testTag("table"), state = state,
                onCellEdit = { row, _, text -> text.isNotBlank().also { if (it) names[row] = text } },
            ) {
                column("Name", width = 100.dp, editable = true) { it }
            }
        }
        val table = onNodeWithTag("table").fetchWidget()
        val window = Rwidget_get_window(table)
        assertTrue(state.endEdit(), "nothing to end")
        // kept
        assertTrue(state.editCell(0, 0))
        Rwindow_inject_text(window, "Plan")
        assertTrue(state.endEdit(commit = true))
        waitForIdle()
        assertEquals("Plan", names[0])
        assertEquals(R_FALSE, Rtable_is_editing(table))
        // refused: the editor stays open
        assertTrue(state.editCell(1, 0))
        Rwindow_inject_text(window, " ")
        assertFalse(state.endEdit(commit = true))
        assertEquals(R_TRUE, Rtable_is_editing(table))
        // forgotten
        assertTrue(state.endEdit(commit = false))
        waitForIdle()
        assertEquals("Test", names[1])
        assertEquals(R_FALSE, Rtable_is_editing(table))
    }
}
