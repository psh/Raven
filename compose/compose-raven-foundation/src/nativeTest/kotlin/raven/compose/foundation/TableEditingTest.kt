package raven.compose.foundation

import androidx.compose.runtime.mutableStateListOf
import raven.cinterop.R_FALSE
import raven.cinterop.R_METRIC_ROW_HEIGHT
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TABLE_COLUMN_CHECK
import raven.cinterop.R_TABLE_COLUMN_PROGRESS
import raven.cinterop.R_TABLE_COLUMN_TEXT
import raven.cinterop.R_TRUE
import raven.cinterop.Rtable_get_column_kind
import raven.cinterop.Rtable_get_frozen_columns
import raven.cinterop.Rtable_is_cell_checked
import raven.cinterop.Rtable_is_column_editable
import raven.cinterop.Rtable_is_editing
import raven.cinterop.Rtheme_get_metric
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.cinterop.Rwindow_inject_text
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Table's cells edited in place, its check and progress columns and frozen columns. */
class TableEditingTest {
    private data class Task(val name: String, val done: Boolean, val progress: String)

    @Test
    fun anEditIsKeptOrRefused() = runRavenTest {
        val tasks = mutableStateListOf(Task("Write", false, "45%"), Task("Test", true, "1"))
        val state = TableState()
        setContent {
            Table(
                tasks, -1, {}, Modifier.size(400.dp, 200.dp).testTag("table"), state = state,
                onCellEdit = { row, column, text ->
                    if (column == 0 && text.isNotBlank()) tasks[row] = tasks[row].copy(name = text)
                    if (column == 1) tasks[row] = tasks[row].copy(done = text == "1")
                    column != 0 || text.isNotBlank()
                },
                frozenColumns = 1,
            ) {
                column("Name", width = 100.dp, editable = true) { it.name }
                column("Done", width = 60.dp, editable = true, kind = TableColumnKind.Check) { if (it.done) "1" else "0" }
                column("Progress", width = 100.dp, kind = TableColumnKind.Progress) { it.progress }
            }
        }
        val table = onNodeWithTag("table").fetchWidget()
        val window = Rwidget_get_window(table)
        assertEquals(R_TABLE_COLUMN_TEXT, Rtable_get_column_kind(table, 0))
        assertEquals(R_TABLE_COLUMN_CHECK, Rtable_get_column_kind(table, 1))
        assertEquals(R_TABLE_COLUMN_PROGRESS, Rtable_get_column_kind(table, 2))
        assertEquals(R_TRUE, Rtable_is_column_editable(table, 1))
        assertEquals(R_FALSE, Rtable_is_column_editable(table, 2))
        assertEquals(1, Rtable_get_frozen_columns(table))

        // An edit kept.
        assertTrue(state.editCell(0, 0))
        Rwindow_inject_text(window, "Plan")
        pressKey(Key.Enter)
        assertEquals("Plan", tasks[0].name)
        assertEquals(R_FALSE, Rtable_is_editing(table))
        // One refused: the editor stays open on the text.
        assertTrue(state.editCell(1, 0))
        Rwindow_inject_text(window, " ")
        pressKey(Key.Enter)
        assertEquals(R_TRUE, Rtable_is_editing(table))
        assertEquals("Test", tasks[1].name)
        pressKey(Key.Escape)
        assertEquals(R_FALSE, Rtable_is_editing(table))

        // A check box toggled arrives as "1".
        val rect = widgetRect(table)
        val rowHeight = Rtheme_get_metric(R_METRIC_ROW_HEIGHT)
        Rwindow_inject_mouse_move(window, rect.x + 1f + 100f + 30f, rect.y + 1f + rowHeight + 4f + rowHeight / 2)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertTrue(tasks[0].done)
        assertEquals(R_TRUE, Rtable_is_cell_checked(table, 0, 1))
        assertFalse(state.editCell(5, 0), "no such row")
    }
}
