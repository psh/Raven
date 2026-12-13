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
import raven.compose.foundation.TreeTable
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
//   TreeTable(hasChildren)     the schema, a group's items read only when it is opened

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

/**
 * The tables and views, each with its columns, indexes and foreign keys, read as they're expanded: a
 * tree table, a column's type beside its name.
 */
@Composable
private fun SchemaTree(state: BrowserState, modifier: Modifier) {
    // (read again after typed SQL changes the database)
    val roots = remember(state.schema, state.version) { state.schema.map { SchemaNode.Object(it) } }
    TreeTable(
        roots, state::children, SchemaNode::key,
        state.treeSelection, { selection ->
            state.treeSelection = selection
            // Choosing a table or view shows its rows.
            val chosen = roots.firstOrNull { it.key in selection }
            if (chosen != null && chosen.obj != state.shown) state.show(chosen.obj)
        },
        state.expanded, { state.expanded = it },
        modifier = modifier.testTag("schema"),
        // A group's items are read only once it is opened: its chevron shows before.
        hasChildren = { it !is SchemaNode.Item },
        guideLines = true,
    ) {
        column("Name", width = 170.dp, sortable = false) { it.name }
        column("Type", fill = 1f, sortable = false) { it.detail }
    }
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
    // A link of a table the user moved loses its route, drawn as Raven's plain Step.
    val links = diagram.links.map { link ->
        if (link.from.nodeKey in state.nodePositions || link.to.nodeKey in state.nodePositions) link.copy(waypoints = emptyList()) else link
    }
    NodeGraph(
        nodes, links, Modifier.fillMaxSize().testTag("diagram"),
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

/** How the diagram's links are drawn: Raven's `LinkShape`, given to the columns they leave. */
enum class DiagramWires(val shape: String) { Curved("Bezier"), Step("Step") }

/** Reads the tables and their foreign keys, the tables laid out in layers ([layeredLayout]), linked by [wires]. */
fun readDiagram(db: Database, wires: DiagramWires = DiagramWires.Step): Diagram {
    val tables = db.schema().filter { !it.isView }.map { it.name }
    val keys = tables.associateWith { db.foreignKeys(it) }
    // The primary key first, then the foreign keys, then the rest, each group in the table's order:
    // the links gather at the top of each table, as short as the rows allow.
    val columns = tables.associateWith { t ->
        val keyed = keys.getValue(t).map { it.from }.toSet()
        db.columns(t).sortedBy { c -> if (c.primaryKey > 0) 0 else if (c.name in keyed) 1 else 2 }
    }
    // A row per column, its name once: the column as an output on the right (what a key refers to),
    // and on the left an input in the same row, unlabelled, shown only on a foreign key's column.
    val outputs = tables.associateWith { t ->
        val wire = mapOf("LinkShape" to wires.shape)
        columns.getValue(t).map { GraphPin("col:${it.name}", it.name + if (it.primaryKey > 0) " (PK)" else "", style = wire) }
    }
    val inputs = tables.associateWith { t ->
        val keyed = keys.getValue(t).groupingBy { it.from }.eachCount()
        columns.getValue(t).map { column ->
            val count = keyed[column.name] ?: 0
            if (count > 0) GraphPin("fk:${column.name}", multiple = count > 1)
            else GraphPin("row:${column.name}", style = HiddenPin)
        }
    }
    val ends = ArrayList<Pair<PinRef, PinRef>>()
    val layoutLinks = ArrayList<LayoutLink>()
    for (table in tables) {
        val row = columns.getValue(table).map { it.name }
        for (key in keys.getValue(table)) {
            val referred = columns[key.table] ?: continue
            val to = key.to.ifEmpty { referred.firstOrNull { it.primaryKey > 0 }?.name ?: "" }
            ends += PinRef(key.table, "col:$to") to PinRef(table, "fk:${key.from}")
            layoutLinks += LayoutLink(key.table, referred.indexOfFirst { it.name == to }.coerceAtLeast(0), table, row.indexOf(key.from).coerceAtLeast(0))
        }
    }
    val boxes = tables.map { t -> diagramBox(t, inputs.getValue(t), outputs.getValue(t)) }
    val layout = layeredLayout(boxes, layoutLinks)
    val positions = layout.positions
    val links = ends.mapIndexed { i, (from, to) -> GraphLink(from, to, animateIn = false, waypoints = if (wires == DiagramWires.Step) layout.routes[i] else emptyList()) }
    val nodes = tables.sortedWith(compareBy({ positions.getValue(it).x }, { positions.getValue(it).y })).map { table ->
        GraphNode(table, table, positions.getValue(table), inputs = inputs.getValue(table), outputs = outputs.getValue(table), deletable = false)
    }
    return Diagram(nodes, links)
}

// A node's size as Raven's node graph makes it (src/widgets/node_graph.c): a 30 header, then pins in
// rows of 24 from 7 below it, inputs and outputs counting their rows apart. Widths are estimated from
// the text (Raven measures them; the layout only needs to keep the layers apart).
private const val NodeHeader = 30f
private const val NodeRow = 24f

/** The left pin of a column that is no foreign key: it keeps the row, and shows nothing. */
private val HiddenPin = mapOf("Shape" to "Hidden")

private fun pinHeight(row: Int) = NodeHeader + 7f + NodeRow * (row + 0.5f)

/** A table's box for the layout, from its title and pins. */
fun diagramBox(title: String, inputs: List<GraphPin>, outputs: List<GraphPin>): LayoutBox {
    val rows = maxOf(inputs.size, outputs.size)
    val widestIn = inputs.maxOfOrNull { it.label.length * 6.2f } ?: 0f
    val widestOut = outputs.maxOfOrNull { it.label.length * 6.2f } ?: 0f
    val width = maxOf(148f, title.length * 7.5f + 30f, widestIn + widestOut + 28f + if (widestIn > 0 && widestOut > 0) 20f else 0f)
    val height = NodeHeader + if (rows > 0) 7f + NodeRow * rows + 5f else 8f
    return LayoutBox(title, width, height, inputs.indices.map(::pinHeight), outputs.indices.map(::pinHeight))
}

/** "100,000 rows". */
fun count(n: Int, noun: String = "row"): String {
    val digits = n.toString().reversed().chunked(3).joinToString(",").reversed()
    return "$digits ${if (n == 1) noun else "${noun}s"}"
}
