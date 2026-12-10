package raven.sample.sqlitebrowser

import co.touchlab.sqliter.Cursor
import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.DatabaseConnection
import co.touchlab.sqliter.FieldType
import co.touchlab.sqliter.JournalMode
import co.touchlab.sqliter.NO_VERSION_CHECK
import co.touchlab.sqliter.createDatabaseManager
import co.touchlab.sqliter.longForQuery
import co.touchlab.sqliter.withStatement
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readBytes
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread

// The sample's SQLite: one connection to the file opened, through Touchlab's SQLiter, used on the UI
// thread. SQLDelight's SqlCursor names no columns and gives no types, which a browser of any
// database needs; SQLiter, the driver under SQLDelight's native one, has both.

/** A table or a view of the database. */
data class SchemaObject(val name: String, val isView: Boolean)

/** A column, as `PRAGMA table_info` gives it. */
data class Column(val name: String, val type: String, val primaryKey: Int, val notNull: Boolean)

/** A foreign key of a table: its [from] column refers to [table]'s [to] column. */
data class ForeignKey(val from: String, val table: String, val to: String)

/** One row read, its values formatted for a text cell ([shown]) and in full ([full]). */
class Row(val shown: List<String>, val full: List<String>)

/** What a statement typed in the SQL tab did. */
sealed interface SqlResult {
    data class Query(val headers: List<String>, val rows: List<Row>, val truncated: Boolean) : SqlResult

    data class Changed(val rows: Int) : SqlResult

    data class Failed(val message: String) : SqlResult
}

/** The end of a table made WITHOUT ROWID (its options, after the closing parenthesis). */
private val WithoutRowid = Regex("""\)[^)]*\bWITHOUT\s+ROWID\b[^)]*$""", RegexOption.IGNORE_CASE)

/** The most rows the SQL tab shows of a query. */
const val SQL_ROW_LIMIT = 10_000

/** A database file, open for reading (what the SQL tab runs may still change it). */
class Database private constructor(val path: String, private val connection: DatabaseConnection) : AutoCloseable {

    /** The tables and views, by name, SQLite's own left out. */
    fun schema(): List<SchemaObject> = query(
        "SELECT name, type FROM sqlite_master WHERE type IN ('table', 'view') AND name NOT LIKE 'sqlite_%' ORDER BY name",
    ) { SchemaObject(it.getString(0), it.getString(1) == "view") }

    fun columns(table: String): List<Column> = query("PRAGMA table_info(${quote(table)})") {
        Column(it.getString(1), if (it.isNull(2)) "" else it.getString(2), it.getLong(5).toInt(), it.getLong(3) != 0L)
    }

    fun indexes(table: String): List<String> = query("PRAGMA index_list(${quote(table)})") { it.getString(1) }

    fun foreignKeys(table: String): List<ForeignKey> = query("PRAGMA foreign_key_list(${quote(table)})") {
        ForeignKey(it.getString(3), it.getString(2), if (it.isNull(4)) "" else it.getString(4))
    }

    fun count(table: String): Int = connection.longForQuery("SELECT COUNT(*) FROM ${quote(table)}").toInt()

    /**
     * Whether [table] has a rowid to page by: a view, or a table made WITHOUT ROWID, has none. Read
     * from its definition, not by trying `SELECT rowid` (SQLiter logs a statement that fails).
     */
    fun hasRowid(table: String): Boolean {
        val found = query("SELECT type, sql FROM sqlite_master WHERE name = '${table.replace("'", "''")}'") {
            it.getString(0) to if (it.isNull(1)) "" else it.getString(1)
        }.firstOrNull() ?: return false
        return found.first == "table" && !WithoutRowid.containsMatchIn(found.second)
    }

    /** Rows [offset] to [offset] + [limit] of [table], in [order] (an `ORDER BY` clause, or none). */
    fun page(table: String, order: String?, offset: Int, limit: Int): List<Row> =
        query("SELECT * FROM ${quote(table)}${order?.let { " ORDER BY $it" } ?: ""} LIMIT $limit OFFSET $offset") { readRow(it) }

    /** Runs the first statement of [sql]: a query's rows (the first [SQL_ROW_LIMIT]), or how many rows changed. */
    fun run(sql: String): SqlResult = try {
        // (withStatement finalizes the statement, which ends its cursor)
        connection.withStatement(sql) {
            val cursor = query()
            run {
                if (cursor.columnCount == 0) {
                    // Not a query: stepping it ran it.
                    cursor.next()
                    SqlResult.Changed(connection.longForQuery("SELECT changes()").toInt())
                } else {
                    val headers = List(cursor.columnCount) { cursor.columnName(it) }
                    val rows = ArrayList<Row>()
                    var truncated = false
                    while (cursor.next()) {
                        if (rows.size == SQL_ROW_LIMIT) {
                            truncated = true
                            break
                        }
                        rows += readRow(cursor)
                    }
                    SqlResult.Query(headers, rows, truncated)
                }
            }
        }
    } catch (e: Exception) {
        SqlResult.Failed(e.message?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: e.toString())
    }

    override fun close() = connection.close()

    private fun <T> query(sql: String, read: (Cursor) -> T): List<T> = connection.withStatement(sql) {
        val cursor = query()
        buildList { while (cursor.next()) add(read(cursor)) }
    }

    companion object {
        /**
         * Opens [path] without changing it: no version check or migration (SQLiter's would write
         * `user_version`), and the journal mode the file already has (WAL is the one kept in the file:
         * byte 18 of its header is 2).
         */
        fun open(path: String): Database {
            val dir = path.substringBeforeLast('/', ".")
            val name = path.substringAfterLast('/')
            val config = DatabaseConfiguration(
                name = name,
                version = NO_VERSION_CHECK,
                create = {},
                journalMode = if (isWal(path)) JournalMode.WAL else JournalMode.DELETE,
                extendedConfig = DatabaseConfiguration.Extended(basePath = dir, foreignKeyConstraints = true),
            )
            return Database(path, createDatabaseManager(config).createMultiThreadedConnection())
        }

        private fun isWal(path: String): Boolean = memScoped {
            val file = fopen(path, "rb") ?: return false
            try {
                val header = allocArray<ByteVar>(20)
                fread(header, 1u, 20u, file).toInt() == 20 && header.readBytes(20)[18].toInt() == 2
            } finally {
                fclose(file)
            }
        }
    }
}

/** [name] as an SQL identifier, quoted. */
fun quote(name: String): String = "\"" + name.replace("\"", "\"\"") + "\""

private fun readRow(cursor: Cursor): Row {
    val full = List(cursor.columnCount) { fullValue(cursor, it) }
    val shown = List(cursor.columnCount) { cellValue(cursor, it, full[it]) }
    return Row(shown, full)
}

/** A value in full, by its own storage type (SQLite lets any column hold any type). */
private fun fullValue(cursor: Cursor, index: Int): String = when (cursor.getType(index)) {
    FieldType.TYPE_NULL -> "NULL"
    FieldType.TYPE_INTEGER -> cursor.getLong(index).toString()
    FieldType.TYPE_FLOAT -> cursor.getDouble(index).toString()
    FieldType.TYPE_TEXT -> cursor.getString(index)
    FieldType.TYPE_BLOB -> blobText(cursor.getBytes(index).size)
}

/** A value for a text cell: text's first line, cut at 200 characters. */
private fun cellValue(cursor: Cursor, index: Int, full: String): String =
    if (cursor.getType(index) == FieldType.TYPE_TEXT) cellText(full) else full

/** The first line of [text], cut at 200 characters with an ellipsis. */
fun cellText(text: String): String {
    val line = text.substringBefore('\n')
    return when {
        line.length > 200 -> line.take(200) + "…"
        line != text -> "$line…"
        else -> line
    }
}

/**
 * A value in full for a cell's tooltip, which Raven doesn't wrap: its lines broken every 80
 * characters, and at most 24 of them, the rest cut with an ellipsis.
 */
fun tooltipText(full: String): String {
    val lines = full.lines().flatMap { line -> if (line.isEmpty()) listOf("") else line.chunked(80) }
    return if (lines.size <= 24) lines.joinToString("\n") else lines.take(24).joinToString("\n") + "…"
}

/** A BLOB's size: `<BLOB 1.2 KB>`. */
fun blobText(size: Int): String = when {
    size < 1024 -> "<BLOB $size B>"
    size < 1024 * 1024 -> "<BLOB ${tenths(size / 1024.0)} KB>"
    else -> "<BLOB ${tenths(size / (1024.0 * 1024.0))} MB>"
}

private fun tenths(value: Double): String {
    val scaled = kotlin.math.round(value * 10).toLong()
    return "${scaled / 10}.${scaled % 10}"
}

/**
 * A table's rows, read as the [raven.compose.foundation.Table] asks for them: the size is a
 * `COUNT(*)`, and each row comes in a page of [PAGE_SIZE] by `LIMIT`/`OFFSET` (ordered by rowid, or
 * [order]), [CACHED_PAGES] pages kept. Made again when the table or the sort changes.
 */
class PagedRows(private val database: Database, private val table: String, order: String?) : AbstractList<Row>() {
    private val order = order ?: if (database.hasRowid(table)) "rowid" else null
    private val pages = LinkedHashMap<Int, List<Row>>()
    override val size: Int = database.count(table)

    /** How many pages were read, for the tests. */
    var pagesRead: Int = 0
        private set

    override fun get(index: Int): Row {
        if (index !in 0 until size) throw IndexOutOfBoundsException("row $index of $size")
        val number = index / PAGE_SIZE
        val page = pages.remove(number) ?: database.page(table, order, number * PAGE_SIZE, PAGE_SIZE).also { pagesRead++ }
        // (the most recently used page last; the oldest goes first)
        pages[number] = page
        if (pages.size > CACHED_PAGES) pages.remove(pages.keys.first())
        return page.getOrElse(index - number * PAGE_SIZE) { Row(emptyList(), emptyList()) }
    }

    companion object {
        const val PAGE_SIZE = 200
        const val CACHED_PAGES = 10
    }
}
