---
status: open
---

# samples/sqlite-browser: build it

A new sample, not a port: a browser of SQLite databases over SQLiter, proving phase 5's lists at scale against real data, as decided in [samples/sqlite-browser](archive/0312-samples-sqlite-browser.md) (its resolution holds every decision this ticket builds).

## Deliverables

- [ ] `co.touchlab:sqliter-driver` 1.3.3 in `libs.versions.toml`, linking `-lsqlite3`; an Apache-2.0 entry in `THIRD_PARTY.md`.
- [ ] `samples/sqlite-browser`: a `HorizontalSplitter` with the schema `TreeView` on the left (tables and views; Columns, Indexes and Foreign keys under each, read as a table is expanded) and three tabs on the right.
- [ ] **Rows**: a read-only `Table` over a lazy list (`COUNT(*)`, 200-row pages by `LIMIT`/`OFFSET`, 10 cached), sorting by `ORDER BY`; values formatted by storage type, full values in tooltips.
- [ ] **SQL**: a `CodeEditor` with a registered SQL language, Cmd/Ctrl+Enter or Run, the first statement's result in a `Table` (headers from `columnName`, 10,000 rows at most, with a note), "N rows changed" and a refresh for other statements, SQLite's errors in red.
- [ ] **Diagram**: a read-only `NodeGraph` of the tables and their foreign keys, laid out by dependency depth; a double click opens a table in Rows.
- [ ] An Open… button and a demo music catalogue made in a temp file at start (about 100,000 tracks).
- [ ] Headless tests over a database made in a temp file: the tree, rows with paging and a sort, the SQL tab's headers, error and refresh, the diagram's nodes and links. Run live on macOS once.
- [ ] Spec section 10's sample entry; port gaps found filed as tickets.
