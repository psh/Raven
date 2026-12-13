@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.sample.sqlitebrowser

import kotlinx.cinterop.toKString
import platform.posix.remove
import raven.cinterop.Rnode_graph_get_link_count
import raven.cinterop.Rnode_graph_get_node_count
import raven.cinterop.Rtable_get_cell
import raven.cinterop.Rtable_get_column_count
import raven.cinterop.Rtable_get_row_count
import raven.cinterop.Rtable_get_column_header
import raven.cinterop.R_METRIC_ROW_HEIGHT
import raven.cinterop.Rtheme_get_metric
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_tooltip
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.TableSort
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SqliteBrowserTest {
    private val path = testPath("browser")
    private lateinit var state: BrowserState

    @AfterTest
    fun clean() {
        if (::state.isInitialized) state.close()
        remove(path)
    }

    private fun RavenTestScope.show(tracks: Int = 5_000) {
        createDemo(path, tracks)
        state = BrowserState().apply { open(path) }
        setContent { SqliteBrowser(state) }
    }

    private fun RavenTestScope.headers(tag: String): List<String> {
        val table = onNodeWithTag(tag).fetchWidget()
        return List(Rtable_get_column_count(table)) { Rtable_get_column_header(table, it)?.toKString().orEmpty() }
    }

    @Test
    fun theTreeHoldsTablesAndViewsAndReadsAGroupWhenAsked() = runRavenTest {
        show()
        onNodeWithTag("path").assertTextEquals(path)
        assertEquals(listOf("album", "artist", "genre", "long_track", "track"), state.schema.map { it.name })
        assertEquals(0, state.groupsRead, "nothing read before a table is expanded")
        val track = SchemaNode.Object(state.schema.first { it.name == "track" })
        val groups = state.children(track)
        assertEquals(listOf("Columns", "Indexes", "Foreign keys"), groups.map { it.text })
        state.expanded = setOf(track.key)
        waitForIdle()
        assertEquals(listOf("id INTEGER · PK", "title TEXT · NOT NULL"), state.children(groups[0]).take(2).map { it.text })
        assertEquals(listOf("album_id → album.id", "genre_id → genre.id").toSet(), state.children(groups[2]).map { it.text }.toSet())
        // A view has its columns only.
        assertEquals(listOf("Columns"), state.children(SchemaNode.Object(state.schema.first { it.isView })).map { it.text })
    }

    @Test
    fun theSchemaIsATreeTableOfNamesAndTypes() = runRavenTest {
        show()
        val schema = onNodeWithTag("schema").fetchWidget()
        assertEquals(listOf("Name", "Type"), headers("schema"))
        fun line(row: Int) = Rtable_get_cell(schema, row, 0)?.toKString() + " | " + Rtable_get_cell(schema, row, 1)?.toKString()
        assertEquals(listOf("album | table", "artist | table"), List(2) { line(it) })
        assertEquals(0, state.groupsRead, "a chevron without reading the groups")
        val track = SchemaNode.Object(state.schema.first { it.name == "track" })
        state.expanded = setOf(track.key, SchemaNode.Group("track", GroupKind.Columns).key)
        waitForIdle()
        val trackRow = state.schema.indexOfFirst { it.name == "track" }
        assertEquals("Columns | ", line(trackRow + 1))
        assertEquals("id | INTEGER · PK", line(trackRow + 2))
        assertEquals("title | TEXT · NOT NULL", line(trackRow + 3))
        assertEquals(1, state.groupsRead, "only the opened group read")
        assertTrue(Rtable_get_row_count(schema) > state.schema.size + 3)
    }

    @Test
    fun theRowsAreReadAPageAtATimeAndSortedByTheirHeader() = runRavenTest {
        show()
        onNodeWithTag("rows title").assertTextEquals("album: 1,000 rows")
        assertEquals(listOf("id", "title", "year", "artist_id", "notes"), headers("rows"))
        assertTrue(state.rows!!.pagesRead <= 2, "only the rows drawn: ${state.rows!!.pagesRead} pages")
        // The biggest table, and a sort by a header: ORDER BY.
        state.show(state.schema.first { it.name == "track" })
        waitForIdle()
        onNodeWithTag("rows title").assertTextEquals("track: 5,000 rows")
        state.sortBy(TableSort(2, descending = true))
        waitForIdle()
        assertEquals("569", state.rows!![0].shown[2], "the longest track first")
        // The row chosen, its values in full beneath the table.
        state.selectedRow = 0
        waitForIdle()
        val first = state.rows!![0]
        onNodeWithTag("row values").assertTextEquals(state.columns.indices.joinToString("\n") { "${state.columns[it].name}: ${first.full[it]}" })
    }

    @Test
    fun typedSqlShowsItsOwnColumnsErrorsAndChanges() = runRavenTest {
        show()
        state.tab = BrowserTab.Sql
        waitForIdle()
        state.sql = "SELECT name AS genre, id FROM genre ORDER BY id"
        onNodeWithTag("run").performClick()
        waitForIdle()
        onNodeWithTag("sql status").assertTextEquals("8 rows.")
        assertEquals(listOf("genre", "id"), headers("sql rows"))
        // Another query, other columns: the Table's headers follow it.
        state.sql = "SELECT title, seconds, rating FROM track LIMIT 3"
        onNodeWithTag("run").performClick()
        waitForIdle()
        assertEquals(listOf("title", "seconds", "rating"), headers("sql rows"))
        state.sql = "SELECT * FROM nowhere"
        onNodeWithTag("run").performClick()
        waitForIdle()
        assertTrue("nowhere" in assertIs<SqlResult.Failed>(state.result).message)
        // A change reads the schema again.
        state.sql = "CREATE TABLE playlist (id INTEGER PRIMARY KEY, name TEXT)"
        Rwidget_focus(onNodeWithTag("sql").fetchWidget())
        pressKey(Key.Enter, meta = true)
        waitForIdle()
        onNodeWithTag("sql status").assertTextEquals("0 rows changed.")
        assertTrue(state.schema.any { it.name == "playlist" })
        assertTrue("\n" !in state.sql, "Cmd+Enter ran the query, not a new line")
    }

    @Test
    fun aCellsTooltipIsItsValueInFull() = runRavenTest {
        show(tracks = 100)
        val table = onNodeWithTag("rows").fetchWidget()
        val rect = widgetRect(table)
        val rowHeight = Rtheme_get_metric(R_METRIC_ROW_HEIGHT)
        // The first row's title, the second column of 140.
        Rwindow_inject_mouse_move(Rwidget_get_window(table), rect.x + 1f + 140f + 40f, rect.y + 1f + rowHeight + 4f + rowHeight / 2)
        waitForIdle()
        assertEquals(tooltipText(state.rows!![0].full[1]), Rwidget_get_tooltip(table)?.toKString())
    }

    @Test
    fun theDiagramHasANodePerTableAndALinkPerForeignKey() = runRavenTest {
        show(tracks = 100)
        val diagram = readDiagram(state.database!!)
        val x = diagram.nodes.associate { it.key to it.position.x }
        assertEquals(setOf("artist", "genre", "album", "track"), x.keys)
        assertTrue(x.getValue("artist") < x.getValue("album") && x.getValue("album") < x.getValue("track"), "in layers by how they refer")
        assertEquals(x.getValue("album"), x.getValue("genre"), "genre beside the one table that refers to it")
        assertEquals(3, diagram.links.size)
        state.tab = BrowserTab.Diagram
        waitForIdle()
        val graph = onNodeWithTag("diagram").fetchWidget()
        assertEquals(4, Rnode_graph_get_node_count(graph))
        assertEquals(3, Rnode_graph_get_link_count(graph))
    }

    @Test
    fun theOpenDialogsFiltersAreValid() {
        // (made when first read: a pattern Raven refuses would throw here, as it did on Open…)
        assertEquals(listOf("*.db", "*.sqlite", "*.sqlite3"), DatabaseFilters.first().patterns)
    }

    @Test
    fun pressingOpenShowsTheDialogAndKeepsTheDatabaseWhenNothingIsChosen() = runRavenTest {
        show(tracks = 100)
        // Headless, the dialog has nothing to choose and returns at once: the filters are built, and
        // the database open stays.
        onNodeWithTag("open").performClick()
        waitForIdle()
        onNodeWithTag("path").assertTextEquals(path)
    }
}
