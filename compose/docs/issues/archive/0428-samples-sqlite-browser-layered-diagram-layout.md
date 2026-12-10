---
status: closed
---

# samples/sqlite-browser: lay the diagram out in layers (Sugiyama)

The Diagram tab's layout (`readDiagram` in `Main.kt`) puts each table in a column by how deep it
refers, then stacks each column top-down in schema order. On anything bigger than the demo's four
tables the wires cross for no reason, foreign-key pins sit far from the keys they point to, and
wires that skip a column run through the tables in it. Finish the layered (Sugiyama) layout the
depth columns began, as the usual ERD layouts do.

## Background

How other database browsers arrange their diagrams (notes in `compose/docs/layout.md`): either an
orthogonal layout (Topology-Shape-Metrics / Kandinsky) or a layered one (Sugiyama); edges attached to
a column's row, not the table's middle; tables offset so linked rows line up; a routing pass through
the channels between tables (A* or Dijkstra, with penalties for bends and overlaps); overlapping
boxes pushed apart while keeping their order (VPSC).

What the sample has already:

- **Row-attached edges**, from `NodeGraph`: a table's columns are output pins on its right and its
  foreign keys input pins on its left, each on its own row
  (`pin.y = header + 7 + 24 · (row + ½)` in `src/widgets/node_graph.c`; inputs and outputs count
  their rows separately).
- **Layer assignment**: depth by longest path to a table that refers to nothing, so every link runs
  left to right.
- **Orthogonal wires without routing**: Raven's `LinkShape` has `Step` (straight runs, one elbow at
  the middle) and `Angled`; neither goes around nodes, and a link takes no waypoints.

Layered, not orthogonal: foreign keys have a direction, the layering is half there, and every step
below is a plain function of the schema, testable without a window.

## Deliverables

- [x] **Cycles and self-references**: break cycles by reversing the back edges of a depth-first
      search, for layering only (the link is still drawn as it is), so a table's layer no longer
      depends on the order tables are visited. Self-references take no part in layering.
- [x] **Long edges**: a placeholder in each layer a link crosses, so it has a lane of its own and
      takes part in ordering.
- [x] **Crossing reduction**: sweeps down and up the layers, ordering each by the barycentre of its
      neighbours' pin rows (not the node's middle), keeping the best order found.
- [x] **Coordinates**: each table placed so its pins line up with the pins they link to (the
      median of the wanted offsets), then a layer's overlaps pushed apart in order (VPSC in one
      dimension, as a layer's tables only stack), with real node heights from Raven's metrics.
      Layers spaced by their widest table.
- [x] Tests over a schema of about 20 tables with a cycle, a self-reference and links that skip
      layers: no two nodes overlap, each link runs left to right unless reversed for a cycle,
      fewer crossings than schema order, the same layout every time.
- [x] Before and after screenshots of that schema.

## Out of scope

- Orthogonal (TSM / Kandinsky) layout.
- Laying out again around a node the user moved (moved nodes keep their place, as now).

## Decisions

- **A column's name shows once, on its row** (2026-12-09): every column is an output on the right,
  labelled; on the left each row has an unlabelled input, shown only on a foreign key's column
  (`Shape` `Hidden` on the others), so a key's mark sits on its column's row. No Raven change.
- **The diagram's rows are grouped** (2026-12-09): the primary key, then the foreign keys, then the
  rest, each group in the table's order (not the declaration order: `PRAGMA foreign_key_list`
  lists the last key first). The links gather at the top of each table as they did with a pin per key.
- **`Step` wires by default** (2026-12-09): kept over curves despite the shared vertical runs,
  until Raven's links take waypoints. `DiagramWires.Curved` stays for comparison.

## Progress

Prototype, 2026-12-09: `DiagramLayout.kt` (`layeredLayout`, a plain function of boxes and links),
`readDiagram` sizing nodes by Raven's metrics. Tests: `DiagramLayoutTest` over `ShopSchema.kt`
(24 tables), and `DiagramPreviewTest`, which writes `build/previews/diagram-{shop,demo}.png`.
On the shop, straight-line crossings fall from 53 (by depth) to 18 (24 before the rows were grouped).

Still to judge from the pictures (as it stood then; see the resolution):

- Long links reserve a lane through the layers they cross, but Raven draws one Bezier from end to
  end, so some still pass over tables (address to orders over supplier). Following the lane needs
  waypoints on Raven's links, the C-side ticket above.
- The link the cycle turns round (warehouse and employee) loops back as Raven draws a backwards wire.
- Widths are estimated from the text (6.2 per character of a pin label), not measured.
- A chain of keys (currency, country, region, address) still steps up a row at each table, the
  key's row below the primary key it refers to.

`Step` wires, 2026-12-09 (`DiagramWires`, `LinkShape` on the column pins; `DiagramPreviewTest`
renders the shop both ways): short links read as an ERD's, but every link in a gap turns at the
same middle, so the vertical runs of different links lie on one another and can't be told apart;
long links turn once, halfway, across the tables between; a pin a few units off its partner makes a
small jog. Each wants something of Raven: an elbow of its own per link (lanes in a gap), and points
for a long link to go through (the placeholders' lanes): waypoints on links.

Routed, 2026-12-09, over [Raven: NodeGraph link waypoints](0429-raven-nodegraph-link-waypoints.md)
(`GraphLink.waypoints`): in each gap a lane per link that goes up or down there, those leaving
higher outermost, the gap widened to its lanes; a long link across the layers between at its
placeholders' heights. No two runs share a lane (`eachLinkThatTurnsHasALaneOfItsOwn`). A table the
user moves takes its links' routes away (Raven's plain `Step`); a link turned round for a cycle and
the self-references keep Raven's own shape.

Clear of tables, no jogs, 2026-12-09: a long link's placeholder keeps 28 from a table in its layer
(12 from another placeholder), so the link crosses the layer clear of the tables' edges
(`longLinksKeepClearOfTables`: 20 at least). The last pass lines each table up with one link from
the left exactly (the median picks one of the values, not their mean), so a chain runs straight;
then a link less than a row out of line is straightened by moving either end, pushing the
neighbours in its way and a long link's placeholders together, when that leaves fewer such jogs;
one that can't becomes a step of a whole row (`noSmallJogs`: no vertical run under 24).

## Resolution

Closed on 2026-12-09, in commits `8f7de3f`, `4e31c83`, `6771f65` and `39e370e` (with Raven's
`eced395` and `14f1a4c`, [0429](0429-raven-nodegraph-link-waypoints.md)).

- **Layout**: `layeredLayout` in `DiagramLayout.kt`, a plain function of boxes and links: cycles
  broken, layers by longest path with sources pulled next to their one referrer, placeholders for
  long links, barycentre ordering by pin rows, coordinates by medians and one-dimensional VPSC,
  small jogs straightened or made a whole row; then a lane per turning link in each gap, and each
  link's route.
- **Rows**: each column once, on its row (an unlabelled input marked only on a foreign key); the
  primary key, the foreign keys, then the rest.
- **Links**: `Step` by default, routed through [Raven: NodeGraph link waypoints](0429-raven-nodegraph-link-waypoints.md);
  a table the user moves loses its links' routes. `DiagramWires.Curved` stays, unrouted.
- **Tests**: `DiagramLayoutTest` over `ShopSchema.kt` (24 tables): no overlaps, left to right but
  for the cycle, deterministic, under half the crossings of the old layout (18 of 53), each
  column once on its row, a lane of its own per turning link, long links 20 clear of tables, no
  vertical run under a row. `DiagramPreviewTest` renders the shop (Step and curved) and the demo.
- **Found on the way**: showing a view logged SQLiter's stack trace, as `hasRowid` tried
  `SELECT rowid`; now read from the schema (`WITHOUT ROWID` in its definition).

**Left as they are**: the link a cycle turns round and the self-references, drawn backwards in
Raven's own shape; widths estimated from the text, not measured; a table moved by the user isn't
laid out around.
