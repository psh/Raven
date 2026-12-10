package raven.sample.sqlitebrowser

import platform.posix.getenv
import platform.posix.getpid
import platform.posix.remove
import kotlinx.cinterop.toKString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A database file of the test's own in the temporary folder. */
internal fun testPath(name: String): String {
    val dir = getenv("TMPDIR")?.toKString()?.trimEnd('/') ?: "/tmp"
    return "$dir/raven-sqlite-test-${getpid()}-$name.db"
}

class DatabaseTest {
    private val path = testPath("data")

    @AfterTest
    fun clean() {
        remove(path)
        remove("$path-wal")
        remove("$path-shm")
    }

    @Test
    fun theDemoHasItsSchema() {
        createDemo(path, tracks = 1_000)
        Database.open(path).use { db ->
            assertEquals(
                listOf(SchemaObject("album", false), SchemaObject("artist", false), SchemaObject("genre", false), SchemaObject("long_track", true), SchemaObject("track", false)),
                db.schema(),
            )
            assertEquals(Column("id", "INTEGER", 1, false), db.columns("track").first())
            assertEquals(Column("title", "TEXT", 0, true), db.columns("track")[1])
            assertEquals(listOf("track_album"), db.indexes("track"))
            assertEquals(setOf(ForeignKey("album_id", "album", "id"), ForeignKey("genre_id", "genre", "id")), db.foreignKeys("track").toSet())
            assertEquals(1_000, db.count("track"))
            assertTrue(!db.hasRowid("long_track") && db.hasRowid("track"))
            // WITHOUT ROWID read from the table's definition, whatever its case and spacing; a
            // column of that name, or a table that isn't there, aren't taken for it.
            db.run("CREATE TABLE kv (k TEXT PRIMARY KEY, v) without  rowid")
            db.run("CREATE TABLE \"it's\" (note TEXT DEFAULT 'WITHOUT ROWID')")
            db.run("CREATE TABLE strict_kv (k TEXT PRIMARY KEY, v TEXT) STRICT, WITHOUT ROWID")
            assertTrue(!db.hasRowid("kv") && db.hasRowid("it's") && !db.hasRowid("strict_kv") && !db.hasRowid("missing"))
        }
    }

    @Test
    fun rowsArePagedAndValuesShownByTheirType() {
        createDemo(path, tracks = 1_000)
        Database.open(path).use { db ->
            val rows = PagedRows(db, "track", null)
            assertEquals(1_000, rows.size)
            assertEquals("1", rows[0].shown[0])
            assertEquals("999", rows[998].shown[0])
            assertEquals(2, rows.pagesRead, "the first page and the last")
            rows[1]
            assertEquals(2, rows.pagesRead, "a page read once")
            // Every fourth track has no rating: NULL.
            assertEquals("NULL", rows[3].shown[3])
            val sorted = PagedRows(db, "track", "${quote("seconds")} DESC")
            assertTrue(sorted[0].shown[2].toInt() >= sorted[1].shown[2].toInt())
            val artists = PagedRows(db, "artist", null)
            assertTrue(artists[9].shown[3].startsWith("<BLOB 1.") && artists[9].shown[3].endsWith(" KB>"), artists[9].shown[3])
            val notes = PagedRows(db, "album", null)[49]
            assertEquals("Recorded live.…", notes.shown[4])
            assertTrue("\n" in notes.full[4])
        }
    }

    @Test
    fun typedSqlNamesItsColumnsChangesRowsAndReportsErrors() {
        createDemo(path, tracks = 1_000)
        Database.open(path).use { db ->
            val query = assertIs<SqlResult.Query>(db.run("SELECT name AS genre, id FROM genre ORDER BY id LIMIT 3"))
            assertEquals(listOf("genre", "id"), query.headers)
            assertEquals(listOf("Rock", "1"), query.rows[0].shown)
            assertEquals(false, query.truncated)
            assertEquals(SqlResult.Changed(8), db.run("UPDATE genre SET name = upper(name)"))
            val failed = assertIs<SqlResult.Failed>(db.run("SELECT * FROM nowhere"))
            assertTrue("nowhere" in failed.message, failed.message)
            // Only the first statement runs.
            db.run("CREATE TABLE extra (x); DROP TABLE genre")
            assertTrue(db.schema().any { it.name == "genre" } && db.schema().any { it.name == "extra" })
        }
    }

    @Test
    fun openingAFileChangesNeitherItsVersionNorItsJournal() {
        createDemo(path, tracks = 10)
        // A file in the legacy journal, with a user_version of its own.
        Database.open(path).use { it.run("PRAGMA user_version = 7") }
        Database.open(path).use { db ->
            assertEquals("7", assertIs<SqlResult.Query>(db.run("PRAGMA user_version")).rows[0].shown[0])
            assertEquals("delete", assertIs<SqlResult.Query>(db.run("PRAGMA journal_mode")).rows[0].shown[0])
        }
        // A WAL file stays WAL.
        Database.open(path).use { it.run("PRAGMA journal_mode = WAL") }
        Database.open(path).use { db ->
            assertEquals("wal", assertIs<SqlResult.Query>(db.run("PRAGMA journal_mode")).rows[0].shown[0])
        }
    }

    @Test
    fun aTooltipIsWrappedAndCut() {
        assertEquals("short", tooltipText("short"))
        assertEquals("a".repeat(80) + "\n" + "a".repeat(20) + "\n\nnext", tooltipText("a".repeat(100) + "\n\nnext"))
        val long = tooltipText((1..40).joinToString("\n") { "line $it" })
        assertEquals(24, long.lines().size)
        assertTrue(long.endsWith("line 24…"))
    }
}
