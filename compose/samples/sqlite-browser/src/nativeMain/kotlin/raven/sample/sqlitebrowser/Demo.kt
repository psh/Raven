package raven.sample.sqlitebrowser

import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.JournalMode
import co.touchlab.sqliter.NO_VERSION_CHECK
import co.touchlab.sqliter.bindBlob
import co.touchlab.sqliter.bindDouble
import co.touchlab.sqliter.bindLong
import co.touchlab.sqliter.bindString
import co.touchlab.sqliter.createDatabaseManager
import co.touchlab.sqliter.withStatement
import co.touchlab.sqliter.withTransaction
import platform.posix.getenv
import platform.posix.getpid
import platform.posix.remove
import kotlinx.cinterop.toKString

// The demo database the sample shows at start: a music catalogue, made in a temporary file. Artists,
// albums and tracks are linked by foreign keys (for the diagram); the tracks are generated, about
// 100,000 of them, so the Rows tab has a big table to page through.

private val Schema = listOf(
    """CREATE TABLE genre (id INTEGER PRIMARY KEY, name TEXT NOT NULL)""",
    """CREATE TABLE artist (id INTEGER PRIMARY KEY, name TEXT NOT NULL, country TEXT, photo BLOB)""",
    """CREATE TABLE album (id INTEGER PRIMARY KEY, title TEXT NOT NULL, year INTEGER,
        artist_id INTEGER NOT NULL REFERENCES artist(id), notes TEXT)""",
    """CREATE TABLE track (id INTEGER PRIMARY KEY, title TEXT NOT NULL, seconds INTEGER NOT NULL,
        rating REAL, album_id INTEGER NOT NULL REFERENCES album(id), genre_id INTEGER REFERENCES genre(id))""",
    """CREATE INDEX track_album ON track(album_id)""",
    """CREATE INDEX album_artist ON album(artist_id)""",
    """CREATE VIEW long_track AS SELECT track.title, album.title AS album, track.seconds FROM track
        JOIN album ON album.id = track.album_id WHERE track.seconds > 420""",
)

private val Genres = listOf("Rock", "Jazz", "Classical", "Electronic", "Folk", "Hip hop", "Ambient", "Blues")
private val Words = listOf(
    "Blue", "Night", "River", "Glass", "Echo", "Northern", "Paper", "Silver", "Quiet", "Storm", "Garden", "Signal",
    "Harbour", "Lantern", "Velvet", "Static", "Copper", "Winter", "Orbit", "Ember",
)
private val Countries = listOf("UK", "US", "France", "Japan", "Brazil", "Iceland", "Nigeria", null)

/** Makes the demo catalogue at [path] (replacing what is there): [tracks] tracks over a fifth as many albums. */
fun createDemo(path: String, tracks: Int = 100_000) {
    remove(path)
    val config = DatabaseConfiguration(
        name = path.substringAfterLast('/'),
        version = NO_VERSION_CHECK,
        create = {},
        // (one file, no -wal beside it)
        journalMode = JournalMode.DELETE,
        extendedConfig = DatabaseConfiguration.Extended(basePath = path.substringBeforeLast('/', ".")),
    )
    val connection = createDatabaseManager(config).createMultiThreadedConnection()
    try {
        connection.withTransaction { db ->
            Schema.forEach { db.rawExecSql(it) }
            db.withStatement("INSERT INTO genre (id, name) VALUES (?, ?)") {
                Genres.forEachIndexed { i, name ->
                    bindLong(1, i + 1L)
                    bindString(2, name)
                    executeInsert()
                    resetStatement()
                }
            }
            val artists = 200
            db.withStatement("INSERT INTO artist (id, name, country, photo) VALUES (?, ?, ?, ?)") {
                for (i in 1..artists) {
                    bindLong(1, i.toLong())
                    bindString(2, "${word(i)} ${word(i * 7 + 3)}")
                    bindString(3, Countries[i % Countries.size])
                    // A small picture for every tenth artist, NULL for the others.
                    bindBlob(4, if (i % 10 == 0) ByteArray(1200 + i) { (it * i).toByte() } else null)
                    executeInsert()
                    resetStatement()
                }
            }
            val albums = (tracks / 5).coerceAtLeast(1)
            db.withStatement("INSERT INTO album (id, title, year, artist_id, notes) VALUES (?, ?, ?, ?, ?)") {
                for (i in 1..albums) {
                    bindLong(1, i.toLong())
                    bindString(2, "${word(i * 3)} ${word(i * 11 + 1)}")
                    bindLong(3, 1960L + i % 65)
                    bindLong(4, 1L + i % artists)
                    bindString(5, if (i % 50 == 0) "Recorded live.\nRemastered in ${1990 + i % 30}." else null)
                    executeInsert()
                    resetStatement()
                }
            }
            db.withStatement("INSERT INTO track (id, title, seconds, rating, album_id, genre_id) VALUES (?, ?, ?, ?, ?, ?)") {
                for (i in 1..tracks) {
                    bindLong(1, i.toLong())
                    bindString(2, "${word(i * 5 + 2)} ${word(i * 13)}${if (i % 7 == 0) " (Reprise)" else ""}")
                    bindLong(3, 90L + (i * 37) % 480)
                    bindDouble(4, if (i % 4 == 0) null else (i % 50) / 10.0)
                    bindLong(5, 1L + (i - 1) / 5 % albums)
                    bindLong(6, if (i % 9 == 0) null else 1L + i % Genres.size)
                    executeInsert()
                    resetStatement()
                }
            }
        }
    } finally {
        connection.close()
    }
}

private fun word(i: Int) = Words[i % Words.size]

/** Where the demo database goes: the temporary folder. */
fun demoPath(): String {
    val dir = getenv("TMPDIR")?.toKString()?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: "/tmp"
    return "$dir/raven-sqlite-browser-${getpid()}.db"
}
