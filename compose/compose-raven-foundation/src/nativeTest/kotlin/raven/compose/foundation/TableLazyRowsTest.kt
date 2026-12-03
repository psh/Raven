package raven.compose.foundation

import androidx.compose.runtime.mutableStateListOf
import raven.cinterop.Rtable_get_cell
import raven.cinterop.Rtable_get_row_count
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A list that makes its rows as they're read, counting the reads: a database's pages, say. */
private class CountingRows(override val size: Int) : AbstractList<String>() {
    var reads = 0

    override fun get(index: Int): String {
        reads++
        return "row $index"
    }
}

class TableLazyRowsTest {
    @Test
    fun aLazyListIsReadOnlyForTheRowsDrawn() = runRavenTest {
        val rows = CountingRows(100_000)
        setContent {
            Table(rows, -1, {}, Modifier.size(300.dp, 200.dp).testTag("table")) { column("Row") { it } }
        }
        val table = onNodeWithTag("table").fetchWidget()
        assertEquals(100_000, Rtable_get_row_count(table))
        assertTrue(rows.reads < 200, "the rows drawn, not every row: ${rows.reads} reads")
    }

    @Test
    fun aSnapshotListChangedInPlaceStillUpdatesTheTable() = runRavenTest {
        val rows = mutableStateListOf("a", "b")
        setContent {
            Table(rows, -1, {}, Modifier.size(300.dp, 200.dp).testTag("table")) { column("Row") { it } }
        }
        val table = onNodeWithTag("table").fetchWidget()
        rows[1] = "changed"
        rows += "c"
        waitForIdle()
        assertEquals(3, Rtable_get_row_count(table))
        assertEquals("changed", Rtable_get_cell(table, 1, 0).toRavenString())
    }
}
