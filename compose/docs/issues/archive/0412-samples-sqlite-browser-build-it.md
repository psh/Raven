---
status: closed
---

# samples/sqlite-browser: build it

A new sample, not a port: a browser of SQLite databases over SQLiter, proving phase 5's lists at scale against real data, as decided in [samples/sqlite-browser](archive/0312-samples-sqlite-browser.md) (its resolution holds every decision this ticket builds).

## Deliverables

- [x] `co.touchlab:sqliter-driver` 1.3.3 in `libs.versions.toml`, linking `-lsqlite3`; an Apache-2.0 entry in `THIRD_PARTY.md`.
- [x] `samples/sqlite-browser`: a `HorizontalSplitter` with the schema `TreeView` on the left (tables and views; Columns, Indexes and Foreign keys under each, read as a table is expanded) and three tabs on the right.
- [x] **Rows**: a read-only `Table` over a lazy list (`COUNT(*)`, 200-row pages by `LIMIT`/`OFFSET`, 10 cached), sorting by `ORDER BY`; values formatted by storage type, full values in tooltips.
- [x] **SQL**: a `CodeEditor` with a registered SQL language, Cmd/Ctrl+Enter or Run, the first statement's result in a `Table` (headers from `columnName`, 10,000 rows at most, with a note), "N rows changed" and a refresh for other statements, SQLite's errors in red.
- [x] **Diagram**: a read-only `NodeGraph` of the tables and their foreign keys, laid out by dependency depth; a double click opens a table in Rows.
- [x] An Open… button and a demo music catalogue made in a temp file at start (about 100,000 tracks).
- [x] Headless tests over a database made in a temp file: the tree, rows with paging and a sort, the SQL tab's headers, error and refresh, the diagram's nodes and links. Run live on macOS once.
- [x] Spec section 10's sample entry; port gaps found filed as tickets.

## Resolution

Built on 2026-12-02.

- **Dependency**: `co.touchlab:sqliter-driver` 1.3.3 (`libs.sqliter`); the sample's binaries link `-lsqlite3` (SQLiter's klib doesn't). `THIRD_PARTY.md` gains a section for what compose-raven's build fetches: SQLiter (the sample only) and ThorVG (`compose-raven-lottie`).
- **`Database.kt`**: `Database.open(path)` with SQLiter's `NO_VERSION_CHECK` (no `user_version` written) and the journal mode the file has (byte 18 of its header: WAL stays WAL); the schema from `sqlite_master` and the `PRAGMA`s; `PagedRows`, a `List` of `COUNT(*)` rows read in 200-row pages by `LIMIT`/`OFFSET` (by `rowid`, or naturally for views and `WITHOUT ROWID` tables), 10 pages cached; `run(sql)`, the first statement, a query's headers from SQLiter's `columnName`, 10,000 rows at most, `changes()` for others, SQLite's message on failure; values by storage type.
- **`Demo.kt`**: the music catalogue (genres, 200 artists with a BLOB photo for every tenth, 20,000 albums with some two-line notes, 100,000 tracks, foreign keys, two indexes, a view), made in a temporary file at start and removed on exit.
- **`Browser.kt`** and **`Main.kt`**: the state and the window: Open…, the schema tree (groups read when first asked for), Rows (sorted by its header, the selected row's values in full beneath, as Raven's Table has no cell tooltips), SQL (a registered SQL language, Cmd/Ctrl+Enter or Run), Diagram (a read-only `NodeGraph`, laid out by how deep each table refers, a double click opening a table).
- **Tests** (8): the data layer (the demo's schema; paging, NULLs, BLOBs and cut text; typed SQL's headers, changes, errors and first statement only; opening leaves `user_version` and the journal mode as they were) and the window (the tree and its lazy groups; the rows read a page at a time, sorted, the selected row's values; typed SQL's own headers changing with each query, an error, a change refreshing the tree, Cmd+Enter; the diagram's 4 nodes and 3 links). Run live on macOS once, on the 100,000-track demo.
- **Port gaps found**: `Table` copied its whole list on every composition (`items.toList()`, to notice in-place changes), which read a lazy list through: fixed in foundation, only a `SnapshotStateList` is copied and any other list is bound by identity and size, with `TableLazyRowsTest` (a 100,000-row list read only for the rows drawn; a snapshot list changed in place still updating). Raven's table has no cell tooltips: filed as [Raven: table cell tooltips](../0413-raven-table-cell-tooltips.md).
- **Spec**: section 10's `samples/sqlite-browser`. Every module's `macosArm64Test` passes.

**Not built here**: Linux (needs `libsqlite3-dev`) and Windows (a sqlite3 library SQLiter can find).
