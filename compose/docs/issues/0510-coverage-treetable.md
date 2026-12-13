---
status: open
---

# Coverage: TreeTable

Raven 0.3.1 adds TreeTable (`R_WIDGET_TREE_TABLE`): a Table whose rows nest, like files and
folders, with columns, guide lines, type-to-search, stored nodes or virtual ones given by callbacks,
and tree grid rows for accessibility. Bind it as a composable.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be (a large virtual tree, expanding,
      revealing a node deep down, selection, sorting within siblings).
- [ ] A sample shows it: `samples/studio` or `samples/workspace` (a file tree with sizes and dates)
      if one fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header row, the widget
      types, the totals and the ceiling.
