package raven.sample.sqlitebrowser

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.TableSort
import raven.compose.ui.geometry.Offset

/**
 * A line of the schema tree: a table or view, one of its groups, or an item of a group. [text] is
 * the line in one, and the tree table shows it as a [name] and a [detail] (a column's type).
 */
sealed interface SchemaNode {
    val key: String
    val text: String
    val name: String get() = text
    val detail: String get() = ""

    data class Object(val obj: SchemaObject) : SchemaNode {
        override val key: String get() = "object:${obj.name}"
        override val text: String get() = if (obj.isView) "${obj.name} (view)" else obj.name
        override val name: String get() = obj.name
        override val detail: String get() = if (obj.isView) "view" else "table"
    }

    data class Group(val table: String, val kind: GroupKind) : SchemaNode {
        override val key: String get() = "group:$table:${kind.name}"
        override val text: String get() = kind.title
    }

    data class Item(val group: Group, val index: Int, override val name: String, override val detail: String = "") : SchemaNode {
        override val key: String get() = "${group.key}:$index"
        override val text: String get() = if (detail.isEmpty()) name else "$name $detail"
    }
}

enum class GroupKind(val title: String) { Columns("Columns"), Indexes("Indexes"), ForeignKeys("Foreign keys") }

/** The tabs on the right. */
enum class BrowserTab { Rows, Sql, Diagram }

/**
 * What the browser shows: the database open, the tree's expansion and selection, the table shown and
 * its sort, the typed SQL and its result, the diagram's moved nodes. Everything reads the database on
 * the UI thread, in small amounts at a time.
 */
@Stable
class BrowserState {
    var database: Database? by mutableStateOf(null)
        private set
    var openError: String? by mutableStateOf(null)
        private set
    var schema: List<SchemaObject> by mutableStateOf(emptyList())
        private set
    var expanded: Set<Any> by mutableStateOf(emptySet())
    var treeSelection: Set<Any> by mutableStateOf(emptySet())
    var tab: BrowserTab by mutableStateOf(BrowserTab.Rows)

    /** The table or view in the Rows tab, its columns and its rows (made again with the sort). */
    var shown: SchemaObject? by mutableStateOf(null)
        private set
    var columns: List<Column> by mutableStateOf(emptyList())
        private set
    var sort: TableSort? by mutableStateOf(null)
        private set
    var rows: PagedRows? by mutableStateOf(null)
        private set
    var selectedRow: Int by mutableIntStateOf(-1)

    var sql: String by mutableStateOf("SELECT title, seconds FROM track ORDER BY seconds DESC LIMIT 100")
    var result: SqlResult? by mutableStateOf(null)
        private set

    /** Where the user moved the diagram's nodes, by table. */
    val nodePositions = mutableStateMapOf<String, Offset>()

    /** Bumped when the database may have changed (typed SQL): the tree's groups are read again. */
    var version: Int by mutableIntStateOf(0)
        private set
    private val groups = HashMap<String, List<SchemaNode>>()

    /** Opens [path] in place of the database open; an error says why it couldn't. */
    fun open(path: String) {
        val opened = try {
            Database.open(path).also { it.schema() }
        } catch (e: Exception) {
            openError = "Couldn't open $path: ${e.message ?: e}"
            return
        }
        database?.close()
        database = opened
        openError = null
        expanded = emptySet()
        treeSelection = emptySet()
        nodePositions.clear()
        result = null
        reload()
        show(schema.firstOrNull { !it.isView })
    }

    fun close() {
        database?.close()
        database = null
    }

    /** Shows [obj]'s rows, unsorted. */
    fun show(obj: SchemaObject?) {
        val db = database
        shown = obj
        sort = null
        selectedRow = -1
        columns = if (obj != null && db != null) db.columns(obj.name) else emptyList()
        rows = if (obj != null && db != null) PagedRows(db, obj.name, null) else null
        obj?.let { treeSelection = setOf(SchemaNode.Object(it).key) }
    }

    /** Sorts the rows shown by a header's column: `ORDER BY`, read again from the first page. */
    fun sortBy(newSort: TableSort?) {
        val db = database ?: return
        val obj = shown ?: return
        sort = newSort
        selectedRow = -1
        val order = newSort?.let { s -> columns.getOrNull(s.column)?.let { "${quote(it.name)} ${if (s.descending) "DESC" else "ASC"}" } }
        rows = PagedRows(db, obj.name, order)
    }

    /** Runs the typed SQL's first statement; one that changes the database refreshes what is shown. */
    fun runSql() {
        val db = database ?: return
        val outcome = db.run(sql)
        result = outcome
        if (outcome is SqlResult.Changed) {
            reload()
            val still = shown?.let { s -> schema.firstOrNull { it.name == s.name } }
            if (still != null) {
                val keep = sort
                show(still)
                if (keep != null) sortBy(keep)
            } else {
                show(schema.firstOrNull { !it.isView })
            }
        }
    }

    /** The children of a tree line: a table's three groups, or a group's items, read when first asked for. */
    fun children(node: SchemaNode): List<SchemaNode> = when (node) {
        is SchemaNode.Object -> GroupKind.entries
            .filter { !(node.obj.isView && it != GroupKind.Columns) }
            .map { SchemaNode.Group(node.obj.name, it) }
        is SchemaNode.Group -> groups.getOrPut(node.key) { readGroup(node) }
        is SchemaNode.Item -> emptyList()
    }

    /** How many groups were read from the database, for the tests. */
    val groupsRead: Int get() = groups.size

    private fun readGroup(group: SchemaNode.Group): List<SchemaNode> {
        val db = database ?: return emptyList()
        val lines = when (group.kind) {
            GroupKind.Columns -> db.columns(group.table).map { column ->
                column.name to buildString {
                    append(column.type)
                    if (column.primaryKey > 0) append(" · PK")
                    if (column.notNull) append(" · NOT NULL")
                }.removePrefix(" · ")
            }
            GroupKind.Indexes -> db.indexes(group.table).map { it to "" }
            GroupKind.ForeignKeys -> db.foreignKeys(group.table).map { "${it.from} → ${it.table}.${it.to}" to "" }
        }
        return lines.mapIndexed { i, (name, detail) -> SchemaNode.Item(group, i, name, detail) }
    }

    private fun reload() {
        schema = database?.schema() ?: emptyList()
        groups.clear()
        version++
    }
}
