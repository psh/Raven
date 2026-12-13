package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.runBlocking
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_METRIC_ROW_HEIGHT
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rtable_get_cell
import raven.cinterop.Rtable_get_row_count
import raven.cinterop.Rtable_get_selected
import raven.cinterop.Rtable_get_sort_column
import raven.cinterop.Rtable_is_sort_descending
import raven.cinterop.Rtheme_get_metric
import raven.cinterop.Rtree_table_get_depth
import raven.cinterop.Rtree_table_get_guide_lines
import raven.cinterop.Rtree_table_get_node_icon
import raven.cinterop.Rtree_table_get_row_node
import raven.cinterop.Rtree_table_is_expanded
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.painter.BitmapPainter
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TreeTable over Raven's virtual tree table. */
class TreeTableTest {
    /** A file, or a folder of [files]. */
    private data class Entry(val name: String, val size: Int = 0, val files: List<Entry>? = null)

    private val tree = listOf(
        Entry(
            "src",
            files = listOf(
                Entry("main.c", 12),
                Entry("ui", files = listOf(Entry("window.c", 30), Entry("table.c", 50))),
            ),
        ),
        Entry("README.md", 3),
        Entry("docs", files = listOf(Entry("guide.md", 7))),
    )

    private fun RavenTestScope.table() = onNodeWithTag("tree").fetchWidget()

    /** The rows shown: each node's name, indented two spaces a level. */
    private fun shown(table: Rid) = List(Rtable_get_row_count(table)) { row ->
        "  ".repeat(Rtree_table_get_depth(table, Rtree_table_get_row_node(table, row))) + Rtable_get_cell(table, row, 0).toRavenString()
    }

    private val rowHeight get() = Rtheme_get_metric(R_METRIC_ROW_HEIGHT)

    private fun click(table: Rid, x: Float, y: Float) {
        val rect = widgetRect(table)
        val window = Rwidget_get_window(table)
        Rwindow_inject_mouse_move(window, rect.x + x, rect.y + y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
    }

    /** The middle of a row's name cell: past the chevron and the indentation of two levels. */
    private fun rowCentre(row: Int) = Offset(1f + 150f, 1f + rowHeight + 4f + rowHeight * row + rowHeight / 2)

    private fun RavenTestScope.clickRow(row: Int) {
        val at = rowCentre(row)
        click(table(), at.x, at.y)
        waitForIdle()
    }

    private fun RavenTestScope.clickFirstHeader() {
        click(table(), 1f + 100f, 1f + (rowHeight + 4f) / 2)
        waitForIdle()
    }

    @Test
    fun theRowsAreTheRootsAndTheChildrenOfOpenItems() = runRavenTest {
        var expanded by mutableStateOf(setOf<Any>())
        var roots by mutableStateOf(tree)
        setContent {
            TreeTable(
                roots, { it.files.orEmpty() }, { it.name }, emptySet(), {}, expanded, { expanded = it },
                Modifier.testTag("tree").fillMaxSize(),
            ) {
                column("Name", width = 240.dp) { it.name }
                column("Size") { if (it.files == null) "${it.size} KB" else "" }
            }
        }
        val table = table()
        assertEquals(listOf("src", "README.md", "docs"), shown(table))
        assertEquals("3 KB", Rtable_get_cell(table, 1, 1).toRavenString())

        expanded = setOf("src", "ui")
        waitForIdle()
        assertEquals(listOf("src", "  main.c", "  ui", "    window.c", "    table.c", "README.md", "docs"), shown(table))

        expanded = setOf("ui")
        waitForIdle()
        assertEquals(listOf("src", "README.md", "docs"), shown(table), "ui stays out of sight inside src")
        expanded = setOf("src", "ui", "docs")
        waitForIdle()
        assertEquals(8, Rtable_get_row_count(table))

        roots = tree.take(2)
        waitForIdle()
        assertEquals(listOf("src", "  main.c", "  ui", "    window.c", "    table.c", "README.md"), shown(table), "a changed tree, shown")
    }

    @Test
    fun expandingIsControlledAndARefusalReverts() = runRavenTest {
        var expanded by mutableStateOf(setOf<Any>())
        var take by mutableStateOf(true)
        val reported = mutableListOf<Set<Any>>()
        var selection by mutableStateOf(setOf<Any>())
        setContent {
            TreeTable(
                tree, { it.files.orEmpty() }, { it.name }, selection, { selection = it },
                expanded, { reported += it; if (take) expanded = it },
                Modifier.testTag("tree").fillMaxSize(),
            ) { column("Name", width = 240.dp) { it.name } }
        }
        val table = table()
        clickRow(0)
        assertEquals(setOf<Any>("src"), selection)
        Rwidget_focus(table)
        pressKey(Key.DirectionRight)
        waitForIdle()
        assertEquals(listOf(setOf<Any>("src")), reported, "Right opens it")
        assertEquals(5, Rtable_get_row_count(table))

        take = false
        pressKey(Key.DirectionLeft)
        waitForIdle()
        assertEquals(emptySet(), reported.last(), "Left closes it")
        assertEquals(5, Rtable_get_row_count(table), "refused, it stays open")
        val src = Rtree_table_get_row_node(table, 0)
        assertEquals(R_TRUE, Rtree_table_is_expanded(table, src))
    }

    @Test
    fun theSelectionIsKeysOfShownItems() = runRavenTest {
        var expanded by mutableStateOf(setOf<Any>("src"))
        var selection by mutableStateOf(setOf<Any>())
        var take by mutableStateOf(true)
        val activated = mutableListOf<String>()
        setContent {
            TreeTable(
                tree, { it.files.orEmpty() }, { it.name }, selection, { if (take) selection = it },
                expanded, { expanded = it }, Modifier.testTag("tree").fillMaxSize(),
                onActivate = { activated += it.name },
            ) { column("Name", width = 240.dp) { it.name } }
        }
        val table = table()
        clickRow(1)
        assertEquals(setOf<Any>("main.c"), selection)
        assertEquals(1, Rtable_get_selected(table))

        take = false
        clickRow(3)
        assertEquals(1, Rtable_get_selected(table), "refused, it reverts")

        selection = setOf("README.md")
        waitForIdle()
        assertEquals(3, Rtable_get_selected(table))
        Rwidget_focus(table)
        pressKey(Key.Enter)
        waitForIdle()
        assertEquals(listOf("README.md"), activated)

        selection = setOf("guide.md")
        waitForIdle()
        assertEquals(-1, Rtable_get_selected(table), "inside a closed item: not selected")
        expanded = setOf("src", "docs")
        waitForIdle()
        assertEquals(5, Rtable_get_selected(table), "selected once shown")
    }

    @Test
    fun severalItemsAreSelected() = runRavenTest {
        var selection by mutableStateOf(setOf<Any>("README.md", "docs"))
        setContent {
            TreeTable(
                tree, { it.files.orEmpty() }, { it.name }, selection, { selection = it },
                setOf("src"), {}, Modifier.testTag("tree").fillMaxSize(), multiSelect = true,
            ) { column("Name", width = 240.dp) { it.name } }
        }
        val table = table()
        assertEquals(setOf(3, 4), raven.compose.ui.tableSelection(table))
        clickRow(1)
        assertEquals(setOf<Any>("main.c"), selection)
    }

    @Test
    fun aHugeTreeIsAskedOnlyForTheRowsDrawn() = runRavenTest {
        val files = List(100_000) { Entry("file $it", it) }
        val folder = Entry("big", files = files)
        var asked = 0
        setContent {
            TreeTable(
                listOf(folder), { it.files.orEmpty() }, { it.name }, emptySet(), {}, setOf("big"), {},
                Modifier.testTag("tree").size(400.dp, 300.dp),
            ) { column("Name", width = 240.dp) { asked++; it.name } }
        }
        val table = table()
        assertEquals(100_001, Rtable_get_row_count(table))
        assertTrue(asked < 200, "only the rows drawn are asked for, not $asked")
    }

    @Test
    fun revealingAnItemOpensWhatIsAboveIt() = runRavenTest {
        var expanded by mutableStateOf(setOf<Any>())
        val state = TreeTableState()
        setContent {
            TreeTable(
                tree, { it.files.orEmpty() }, { it.name }, emptySet(), {}, expanded, { expanded = it },
                Modifier.testTag("tree").fillMaxSize(), state = state,
            ) { column("Name", width = 240.dp) { it.name } }
        }
        val table = table()
        runBlocking { state.revealItem("table.c") }
        waitForIdle()
        assertEquals(setOf<Any>("src", "ui"), expanded)
        assertEquals(listOf("src", "  main.c", "  ui", "    window.c", "    table.c", "README.md", "docs"), shown(table))
        assertEquals("README.md", state.itemAt(rowCentre(5)))
        assertNull(state.itemAt(rowCentre(40)), "the empty space")
    }

    @Test
    fun sortingIsTheAppsWithinEachItem() = runRavenTest {
        var sort by mutableStateOf<TableSort?>(null)
        setContent {
            fun order(list: List<Entry>) = when (sort) {
                null -> list
                else -> if (sort!!.descending) list.sortedByDescending { it.name } else list.sortedBy { it.name }
            }
            TreeTable(
                order(tree), { order(it.files.orEmpty()) }, { it.name }, emptySet(), {}, setOf("src", "ui"), {},
                Modifier.testTag("tree").fillMaxSize(), sort = sort, onSortChange = { sort = it },
            ) { column("Name", width = 240.dp) { it.name } }
        }
        val table = table()
        clickFirstHeader()
        assertEquals(TableSort(0, false), sort)
        assertEquals(0 to R_FALSE, Rtable_get_sort_column(table) to Rtable_is_sort_descending(table))
        assertEquals(listOf("README.md", "docs", "src", "  main.c", "  ui", "    table.c", "    window.c"), shown(table), "the hierarchy stays")
    }

    @Test
    fun iconsAndGuideLines() = runRavenTest {
        var guides by mutableStateOf(false)
        setContent {
            val folder = remember { BitmapPainter(ImageBitmap(2, 2, ByteArray(16) { -1 })) }
            TreeTable(
                tree, { it.files.orEmpty() }, { it.name }, emptySet(), {}, emptySet(), {},
                Modifier.testTag("tree").fillMaxSize(), hasChildren = { it.files != null },
                nodeIcon = { if (it.files != null) folder else null }, guideLines = guides,
            ) { column("Name", width = 240.dp) { it.name } }
        }
        val table = table()
        val src = Rtree_table_get_row_node(table, 0)
        val readme = Rtree_table_get_row_node(table, 1)
        assertTrue(Rtree_table_get_node_icon(table, src) != R_INVALID_ID, "a folder's icon")
        assertEquals(R_INVALID_ID, Rtree_table_get_node_icon(table, readme), "a file has none")
        guides = true
        waitForIdle()
        assertEquals(R_TRUE, Rtree_table_get_guide_lines(table))
    }
}
