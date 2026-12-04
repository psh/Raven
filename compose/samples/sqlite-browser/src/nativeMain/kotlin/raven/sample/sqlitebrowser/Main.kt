package raven.sample.sqlitebrowser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import platform.posix.remove
import raven.compose.foundation.Button
import raven.compose.foundation.CodeEditor
import raven.compose.foundation.CodeEditorLanguage
import raven.compose.foundation.FileFilter
import raven.compose.foundation.GraphLink
import raven.compose.foundation.GraphNode
import raven.compose.foundation.GraphPin
import raven.compose.foundation.NodeGraph
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.PinRef
import raven.compose.foundation.TabView
import raven.compose.foundation.Table
import raven.compose.foundation.Text
import raven.compose.foundation.TreeView
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.HorizontalSplitter
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.openFileDialog
import raven.compose.foundation.rememberCodeEditorLanguage
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyEventType
import raven.compose.ui.input.key.onKeyEvent
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

// A browser of SQLite databases, not a port: the schema on the left, and on the right a table's rows
// (read a page at a time as the Table asks for them), typed SQL, and a diagram of the foreign keys.
// It starts on the database file given, or on a demo music catalogue of 100,000 tracks made in a
// temporary file: samples/sqlite-browser/launch-sqlite-browser [file.db].
//
//   Table(PagedRows(...))      a List whose rows are read in pages of LIMIT/OFFSET as they're drawn
//   CodeEditor(language)       SQL highlighting the sample registers
//   NodeGraph(readOnly)        a node per table, a link per foreign key
//   Table(cellTooltip)         a cell's value in full when the pointer rests on it

fun main(args: Array<String>) {
    // A database file given opens in place of the demo, which is made only when none is.
    val given = args.firstOrNull()
    val demo = demoPath()
    if (given == null) createDemo(demo)
    try {
        application {
            RavenTheme(dark = true) {
                Window(
                    onCloseRequest = ::exitApplication,
                    state = rememberWindowState(size = DpSize(1200.dp, 760.dp)),
                    title = "Raven - SQLite browser",
                ) { SqliteBrowser(remember { BrowserState().apply { open(given ?: demo) } }) }
            }
        }
    } finally {
        if (given == null) remove(demo)
    }
}

/** The window's content: a toolbar, the schema tree, and the three tabs. */
@Composable
fun SqliteBrowser(state: BrowserState) {
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton({
                scope.launch {
                    openFileDialog(DatabaseFilters, title = "Open a SQLite database").firstOrNull()?.let(state::open)
                }
            }, Modifier.testTag("open")) { Text("Open…") }
            Text(state.database?.path ?: "No database", Modifier.alpha(0.7f).testTag("path"))
            state.openError?.let { Text(it, color = ErrorColor) }
        }
        HorizontalSplitter(Modifier.fillMaxSize()) {
            SchemaTree(state, Modifier.weight(1f))
            TabView(state.tab.ordinal, { state.tab = BrowserTab.entries[it] }, Modifier.weight(3f).testTag("tabs")) {
                Tab("Rows") { RowsTab(state) }
                Tab("SQL") { SqlTab(state) }
                Tab("Diagram") { if (state.tab == BrowserTab.Diagram) DiagramTab(state) }
            }
        }
    }
}

private val ErrorColor = Color(0.95f, 0.35f, 0.35f)

/** The kinds of file the Open… dialog offers: each pattern on its own. */
val DatabaseFilters: List<FileFilter> = listOf(
    FileFilter("SQLite databases", "*.db", "*.sqlite", "*.sqlite3"),
    FileFilter("All files", "*"),
)

/** The tables and views, each with its columns, indexes and foreign keys, read as they're expanded. */
@Composable
private fun SchemaTree(state: BrowserState, modifier: Modifier) {
    // (read again after typed SQL changes the database)
    val roots = remember(state.schema, state.version) { state.schema.map { SchemaNode.Object(it) } }
    TreeView(
        roots, state::children, SchemaNode::text, SchemaNode::key,
        state.treeSelection, { selection ->
            state.treeSelection = selection
            // Choosing a table or view shows its rows.
            val chosen = roots.firstOrNull { it.key in selection }
            if (chosen != null && chosen.obj != state.shown) state.show(chosen.obj)
        },
        state.expanded, { state.expanded = it },
        modifier = modifier.testTag("schema"),
    )
}

/** A table's rows, sorted by a header, a cell's value in full as its tooltip and the selected row's beneath. */
@Composable
private fun RowsTab(state: BrowserState) {
    val shown = state.shown
    val rows = state.rows
    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            if (shown == null || rows == null) "No table" else "${shown.name}: ${count(rows.size)}",
            Modifier.testTag("rows title"),
        )
        val columns = state.columns
        Table(
            rows ?: emptyList(), state.selectedRow, { state.selectedRow = it }, Modifier.weight(1f).fillMaxWidth().testTag("rows"),
            sort = state.sort, onSortChange = state::sortBy, gridLines = true,
            cellTooltip = { row, column -> rows?.getOrNull(row)?.full?.getOrNull(column)?.let(::tooltipText) },
        ) {
            columns.forEachIndexed { i, column -> column(column.name, width = 140.dp) { it.shown.getOrElse(i) { "" } } }
        }
        // The full values of the row chosen, to read several at once.
        val selected = rows?.takeIf { state.selectedRow in 0 until it.size }?.get(state.selectedRow)
        Text(
            selected?.let { row -> columns.indices.joinToString("\n") { "${columns[it].name}: ${row.full.getOrElse(it) { "" }}" } }
                ?: "Choose a row to see its values in full.",
            Modifier.fillMaxWidth().alpha(0.8f).testTag("row values"),
            softWrap = true,
        )
    }
}

/** SQL highlighting for the editor: Raven has none of its own. */
val SqlLanguage: CodeEditorLanguage = CodeEditorLanguage(
    name = "SQL",
    extensions = listOf("sql"),
    keywords = listOf(
        "SELECT", "FROM", "WHERE", "AND", "OR", "NOT", "IN", "IS", "NULL", "LIKE", "GLOB", "BETWEEN", "ORDER", "BY",
        "GROUP", "HAVING", "LIMIT", "OFFSET", "ASC", "DESC", "AS", "JOIN", "LEFT", "INNER", "OUTER", "CROSS", "ON",
        "USING", "UNION", "ALL", "DISTINCT", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE",
        "VIEW", "INDEX", "DROP", "ALTER", "ADD", "PRIMARY", "KEY", "REFERENCES", "FOREIGN", "UNIQUE", "DEFAULT",
        "CASE", "WHEN", "THEN", "ELSE", "END", "EXISTS", "WITH", "PRAGMA", "BEGIN", "COMMIT", "ROLLBACK",
        "select", "from", "where", "and", "or", "not", "in", "is", "null", "like", "order", "by", "group", "having",
        "limit", "offset", "asc", "desc", "as", "join", "left", "on", "union", "distinct", "insert", "into", "values",
        "update", "set", "delete", "create", "table", "view", "index", "drop", "case", "when", "then", "else", "end",
        "with", "pragma",
    ),
    types = listOf("INTEGER", "REAL", "TEXT", "BLOB", "NUMERIC", "integer", "real", "text", "blob"),
    constants = listOf("TRUE", "FALSE", "CURRENT_TIMESTAMP", "true", "false"),
    lineComment = "--",
    blockCommentStart = "/*",
    blockCommentEnd = "*/",
    stringQuotes = "'\"",
)

/** Typed SQL, run with Cmd/Ctrl+Enter or Run: a query's rows, or what changed, or SQLite's error. */
@Composable
private fun SqlTab(state: BrowserState) {
    val language = rememberCodeEditorLanguage(SqlLanguage)
    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CodeEditor(
            state.sql, { state.sql = it },
            Modifier.fillMaxWidth().height(150.dp).testTag("sql").onKeyEvent { event ->
                val run = event.type == KeyEventType.KeyDown && event.key == Key.Enter && (event.isMetaPressed || event.isCtrlPressed)
                if (run) state.runSql()
                run
            },
            language = language,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(state::runSql, Modifier.testTag("run")) { Text("Run") }
            Text("Cmd/Ctrl+Enter runs the first statement.", Modifier.alpha(0.6f))
        }
        when (val result = state.result) {
            null -> Text("Nothing run yet.", Modifier.alpha(0.6f).testTag("sql status"))
            is SqlResult.Failed -> Text(result.message, Modifier.testTag("sql status"), color = ErrorColor, softWrap = true)
            is SqlResult.Changed -> Text("${count(result.rows, "row")} changed.", Modifier.testTag("sql status"))
            is SqlResult.Query -> {
                Text(
                    "${count(result.rows.size)}${if (result.truncated) ", the first $SQL_ROW_LIMIT shown" else ""}.",
                    Modifier.testTag("sql status"),
                )
                Table(
                    result.rows, -1, {}, Modifier.weight(1f).fillMaxWidth().testTag("sql rows"), gridLines = true,
                    cellTooltip = { row, column -> result.rows.getOrNull(row)?.full?.getOrNull(column)?.let(::tooltipText) },
                ) {
                    result.headers.forEachIndexed { i, header -> column(header, width = 140.dp, sortable = false) { it.shown.getOrElse(i) { "" } } }
                }
            }
        }
    }
}

/** A node per table, its columns as output pins and its foreign keys as input pins, a link per foreign key. */
@Composable
private fun DiagramTab(state: BrowserState) {
    val db = state.database ?: return
    val diagram = remember(db, state.version) { readDiagram(db) }
    val nodes = diagram.nodes.map { node -> state.nodePositions[node.key as String]?.let { node.copy(position = it) } ?: node }
    NodeGraph(
        nodes, diagram.links, Modifier.fillMaxSize().testTag("diagram"),
        onNodeMove = { key, position -> state.nodePositions[key as String] = position },
        onNodeActivate = { key ->
            state.schema.firstOrNull { it.name == key }?.let {
                state.show(it)
                state.tab = BrowserTab.Rows
            }
        },
        readOnly = true,
    )
}

/** The diagram of a database's tables. */
class Diagram(val nodes: List<GraphNode>, val links: List<GraphLink>)

/** Reads the tables and their foreign keys, the tables laid out in columns by how deep they refer. */
fun readDiagram(db: Database): Diagram {
    val tables = db.schema().filter { !it.isView }.map { it.name }
    val columns = tables.associateWith { db.columns(it) }
    val keys = tables.associateWith { db.foreignKeys(it) }
    val depth = HashMap<String, Int>()
    fun depthOf(table: String, seen: Set<String> = emptySet()): Int = depth.getOrPut(table) {
        val refs = keys[table].orEmpty().map { it.table }.filter { it in columns && it !in seen && it != table }
        if (refs.isEmpty()) 0 else 1 + refs.maxOf { depthOf(it, seen + table) }
    }
    val placed = HashMap<Int, Float>()
    val nodes = tables.sortedBy { depthOf(it) }.map { table ->
        val d = depthOf(table)
        val y = placed.getOrElse(d) { 0f }
        val cols = columns.getValue(table).sortedByDescending { it.primaryKey > 0 }
        val fks = keys.getValue(table)
        placed[d] = y + 70f + 26f * maxOf(cols.size, fks.size)
        GraphNode(
            table, table, Offset(40f + d * 300f, 40f + y),
            inputs = fks.map { GraphPin("fk:${it.from}", it.from) },
            outputs = cols.map { GraphPin("col:${it.name}", it.name + if (it.primaryKey > 0) " (PK)" else "") },
            deletable = false,
        )
    }
    val links = tables.flatMap { table ->
        keys.getValue(table).filter { it.table in columns }.map { key ->
            val to = key.to.ifEmpty { columns.getValue(key.table).firstOrNull { it.primaryKey > 0 }?.name ?: "" }
            GraphLink(PinRef(key.table, "col:$to"), PinRef(table, "fk:${key.from}"), animateIn = false)
        }
    }
    return Diagram(nodes, links)
}

/** "100,000 rows". */
fun count(n: Int, noun: String = "row"): String {
    val digits = n.toString().reversed().chunked(3).joinToString(",").reversed()
    return "$digits ${if (n == 1) noun else "${noun}s"}"
}
