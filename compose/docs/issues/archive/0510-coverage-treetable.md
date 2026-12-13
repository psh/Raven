---
status: closed
---

# Coverage: TreeTable

Raven 0.3.1 adds TreeTable (`R_WIDGET_TREE_TABLE`): a Table whose rows nest, like files and
folders, with columns, guide lines, type-to-search, stored nodes or virtual ones given by callbacks,
and tree grid rows for accessibility. Bind it as a composable.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](0509-merge-raven-0-3-1-into-compose-raven.md).

31 functions (`Rtree_table_*`, in `raven_controls.h`), and the Table functions it shares for
columns, sorting and selection.

## Nodes

- Stored: `add_node`, `insert_node`, `remove_node`, `move_node`, `is_node_valid`,
  `get_node_count`, `get_parent`, `get_child_count`, `get_child`, `get_depth`,
  `set_node_cell`, `get_node_cell`, `set_node_icon`, `get_node_icon`, `set_node_has_children`.
- Virtual: `set_virtual` (child count, child, has children, cell text), `set_icon_callback`,
  `refresh`.

## Expanding, rows and selection

`set_expanded`, `is_expanded`, `expand_all`, `collapse_all`, `set_expanded_callback`,
`get_row_node`, `get_node_row`, `reveal_node`, `select_node`, `get_selected_node`,
`set_guide_lines`, `get_guide_lines`, `set_type_search`.

Proposed: `TreeTable(roots, children = { node -> … }, key, columns, …)` on the virtual callbacks,
as `Table` is lazy over its rows, with the same `TableColumn`s, sorting and selection; a
`TreeTableState` holding what is expanded (`expand`, `collapse`, `expandAll`, `reveal`), observed
through the expanded callback; icons from a `Painter` per node. The stored-node functions are
probably written off (Compose gives the whole tree), as `Rtable_add_row` was.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be (a large virtual tree, expanding,
      revealing a node deep down, selection, sorting within siblings).
- [x] A sample shows it: `samples/studio` or `samples/workspace` (a file tree with sizes and dates)
      if one fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header row, the widget
      types, the totals and the ceiling.

## Resolution

Built on 2026-12-13.

- **`TreeTable(roots, children, key, selection, onSelectionChange, expanded, onExpandedChange, …,
  columns)`**, over Raven's virtual tree table (`Rtree_table_set_virtual`): a `Table`'s columns
  (`TableScope`, shared), a `TreeView`'s controlled keys. Each key gets a number for as long as the
  tree table lives, which Raven names its node by. `hasChildren` draws a chevron before the children
  are read; `nodeIcon` gives a `Painter` (its texture, `Rtree_table_set_icon_callback`); `sort` and
  `onSortChange` are the app's, as in a Table, sorting each item's children; `onActivate`,
  `multiSelect`, `headerVisible`, `gridLines`, `striped`, `guideLines` and `typeSearch`.
- **The model** is shown again after each user change (`WidgetModelShown`): the nodes asked for
  again (`Rtree_table_refresh`), what is open set from the roots down (`Rtree_table_is_expanded`,
  `Rtree_table_set_expanded`: Raven opens a virtual node only once its row is shown), then the
  selected keys' rows (`Rtree_table_get_node_row`). An expansion or a selection the app doesn't take
  reverts. While the binding does this, Raven's expanded and selection callbacks are not dispatched
  (`treeTableShowing`).
- **`TreeTableState`**: `revealItem(key)` finds the item from the roots, calls `onExpandedChange`
  with what is above it, and scrolls to it once shown; `itemAt(position)` (`Rtable_get_row_at`,
  `Rtree_table_get_row_node`).
- **Two Raven details**. A Table's columns made again clear its rows, and with them a virtual tree,
  so the binding makes the tree virtual again after its columns change (`treeTableVirtualAgain`).
  `Rtable_get_row_at` (the fork's, older than TreeTable) took a plain Table only; it takes a tree
  table now, as every `Rtable_*` does.
- **Written off** (`never-mapped.txt`): `expand_all` and `collapse_all` (the expanded set stands for
  them: the app passes every key), `reveal_node` and `select_node` (they reveal stored nodes; a
  virtual tree is revealed through `revealItem` and selected by its rows). The stored tree's nodes
  (`add_node`, `insert_node`, `remove_node`, `move_node`, `set_node_cell`, `set_node_icon`,
  `set_node_has_children`) are counted one by one, as `Rtable_add_row` is, and the 10 getters as
  getters.
- **Tests**: `TreeTableTest` (8): the rows of open items, a changed tree; Right and Left, a refusal
  reverting; the selection by keys, only of shown items, activation; several selected; 100,000
  children asking only for the rows drawn; `revealItem` and `itemAt`; sorting within each item;
  icons and guide lines.
- **Sample**: `samples/sqlite-browser`'s schema is a tree table now, a column's type beside its name,
  a group's items read only once it is opened (`hasChildren`);
  `SqliteBrowserTest.theSchemaIsATreeTableOfNamesAndTypes`.
- `api-coverage.md`: 1,196 of the 1,345 functions a Compose binding can use (89%), 56 of 62
  widget types.
