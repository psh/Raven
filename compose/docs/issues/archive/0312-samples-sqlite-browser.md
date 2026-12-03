---
status: closed
wayfinder: grilling
blocked_by: []
assignee: paul
---

# samples/sqlite-browser

## Question

What should `samples/sqlite-browser` be: a new sample, not a port, that browses a SQLite database
through SQLDelight's `SqlDriver` (its Kotlin/Native driver, `NativeSqliteDriver`), as a proof of
phase 5's lists at scale against real data? Decide the scope, the shape, and what it proves.

**The basic sample** is a `HorizontalSplitter`:

- **Left**: a `TreeView` of the database's tables, each expanding to a list of its columns (name,
  type, primary key, not null).
- **Right**: a `Table` of the selected table's rows, read through the driver.

**Extensions** beyond the basic sample, each to be kept, split into its own ticket, or dropped:

- **SQL entry**: a `CodeEditor` with SQL highlighting, running what is typed and showing the
  result in the `Table`, with errors shown.
- **A table diagram**: a `NodeGraph` with a node for each table (its columns as pins) and an edge
  for each foreign key. This waits on
  [Specialist widgets: NodeGraph, the composable](archive/0281-specialist-widgets-nodegraph-the-composable.md).

Some questions to grill:

- **The schema**: is it read with `sqlite_master` and `PRAGMA table_info` /
  `PRAGMA foreign_key_list` through `executeQuery`? Do views, indexes and triggers belong in the
  tree?
- **Arbitrary SQL**: `SqlCursor` reads columns by index only and gives no column count or names.
  How does a result of typed SQL get its headers? A prepared `SELECT * FROM (...) LIMIT 0`
  doesn't name the columns either. Options include a small cinterop to `sqlite3_column_count` and
  `sqlite3_column_name`, or reading `PRAGMA`s for plain table views only.
- **Size**: the `Table` is virtual, so how are rows fetched for a big table? Options are all at
  once, pages of `LIMIT`/`OFFSET` as Raven asks for cells, or a row count first. How does sorting
  map onto `ORDER BY`?
- **Values**: how are NULLs, BLOBs and long texts shown in a text cell? How are types told apart
  (`getLong`, `getDouble`, `getString`, `getBytes` by the column's declared type)?
- **Editing**: is the sample read-only? Raven's Table has editable cells, which compose-raven
  doesn't bind yet.
- **Opening a file**: through `FileDialog`/`openFileDialog`, a recent-files list, and a demo
  database the sample creates when it starts (which tables, with foreign keys for the diagram)?
- **The dependency**: SQLDelight's runtime and native driver (Apache 2.0), which link the
  system's `libsqlite3`. Does it build on each target (macOS now; Linux and Windows later)?
  Which version matches the Kotlin version, and how is it recorded in `THIRD_PARTY.md`?
- **Tests**: a headless test over a database made in a temporary file, checking the tree, the
  rows, the selection, and (with the extension) the SQL entry and its errors.
- **What it proves**: which port gaps it might find, such as a Table's headers changing with each
  query, or a tree of tables and columns loaded lazily.

## Resolution

Grilled on 2026-12-02. Facts found first: SQLDelight 2.4.1's `SqlCursor` gives no column names or types, but SQLiter 1.3.3 (Touchlab, under SQLDelight's `NativeSqliteDriver`) has `columnCount`, `columnName` and `getType`; both publish `macosArm64`, `linuxX64` and `mingwX64` and link the system's `libsqlite3`. `NodeGraph`, `Table`'s editable cells and `CodeEditor`'s registered languages are built; Raven has no SQL highlighting of its own. compose-raven's `Table` takes a `List<T>` and asks only for the cells it draws.

Decided:

1. **Data layer**: SQLiter directly (`co.touchlab:sqliter-driver`), not SQLDelight, whose generated, typed queries a browser of arbitrary databases doesn't use.
2. **Scope**: one sample with the basic browser and both extensions, the right side three tabs: Rows, SQL, Diagram.
3. **Schema tree**: tables and views (from `sqlite_master`), each expanding to Columns (`PRAGMA table_info`: name, type, PK, NOT NULL), Indexes (`PRAGMA index_list`) and Foreign keys (`PRAGMA foreign_key_list`); triggers and `sqlite_` tables left out.
4. **Opening**: an Open… button (`openFileDialog`, `.db`, `.sqlite`, `.sqlite3`); at start, a demo database made in a temp file, a music catalogue (artists, albums, tracks, with foreign keys) with about 100,000 generated tracks. No recent files.
5. **Read-only**: `onCellEdit` unused; typed SQL may still change the database.
6. **Fetching and sorting**: a lazy `List` whose size is `COUNT(*)` and whose `get` reads 200-row pages (`LIMIT`/`OFFSET`, ordered by `rowid`, or naturally for views and `WITHOUT ROWID` tables), up to 10 pages cached; a header's sort becomes `ORDER BY` and a fresh list. On the UI thread.
7. **Values**: by each cell's storage type (`getType`): `NULL`, numbers as printed, text's first line cut at 200 characters with `…`, `<BLOB 1.2 KB>`; the full value in a tooltip.
8. **SQL tab**: a `CodeEditor` with a SQL language the sample registers, Cmd/Ctrl+Enter or Run; the first statement only; a query's result in a `Table` with headers from `columnName`, capped at 10,000 rows with a note; others say "N rows changed" and refresh the tree and the open table; SQLite's error in red under the editor. No history.
9. **Diagram tab**: a read-only `NodeGraph`, a node per table (an output pin per column, PK first; an input pin per foreign-key column), a link per foreign key, laid out in columns by dependency depth, nodes movable but not saved; a double click opens the table in Rows.
10. **Dependency**: `sqliter-driver` 1.3.3 in `libs.versions.toml`, Apache-2.0 in `THIRD_PARTY.md`; macOS built and tested now, Linux needing `libsqlite3-dev` and Windows a sqlite3 library, noted.
11. **Tests and proof**: headless, over a database made in a temp file: the tree, rows with paging past 1,000 rows and a sort, the SQL tab's headers, an error and a refresh, the diagram's nodes and links. It proves virtual tables at scale with no port change, a `Table` whose columns change with each query, and a tree loaded as it expands; gaps it finds become tickets.

Filed for the build: [samples/sqlite-browser: build it](../0412-samples-sqlite-browser-build-it.md).
