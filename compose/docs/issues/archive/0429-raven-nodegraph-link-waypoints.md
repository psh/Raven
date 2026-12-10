---
status: closed
---

# Raven: NodeGraph link waypoints

Let the application give a NodeGraph link points to go through, so a layout can route its links:
each link of a gap its own lane, a long link through the lanes it keeps in the layers it crosses.
Spec: [11: change 40](../../spec.md#11-required-raven-changes). Found by
[samples/sqlite-browser: lay the diagram out in layers](../0428-samples-sqlite-browser-layered-diagram-layout.md):
with `Step` links, every link of a gap turns at the same middle, their vertical runs lie on one
another, and a long link turns once, across the tables between.

## The API

```c
/**
 * @brief Points a link goes through, on the canvas, between its output and its input (count 0:
 * none, the link drawn as before). `xy` holds x, y pairs, 16 at most.
 * A Step link runs through them square: from its output across to the first point's x, down or up
 * to its y, across to the next point's x, and so on, then from the last up or down to the input's
 * height and across into it; so each point is a lane (its x) and the height the link leaves it at
 * (its y), and the runs stay square when a node moves. The other shapes go from point to point,
 * Straight sharp, Angled and Bezier with rounded corners. Kept as given when nodes move: the
 * application lays the links out again, or takes the points away.
 */
RAVEN_API void Rnode_graph_set_link_waypoints(Rid graph, int link, const float* xy, int count);
/** @return The number of the link's points, copying at most `max` of them into `xy` (which may be NULL). */
RAVEN_API int Rnode_graph_get_link_waypoints(Rid graph, int link, float* xy, int max);
```

## Deliverables

- [x] `Rnode_graph_set_link_waypoints` and `Rnode_graph_get_link_waypoints` in `raven_tools.h`,
      16 points at most; more, or a link that isn't one, an error.
- [x] `src/widgets/node_graph.c`: a link's points kept and freed with it; the path built through
      them for drawing, picking, drawing in, the flow's pulses and the ghost of a link going away;
      room in a path for the corners of 16 points.
- [x] A C test: the points read back; a Step link's path square through them (it passes the
      points and the corners between them, and a node moved leaves it square); count 0 restoring
      the plain shape; an error for too many; the link picked where it runs, not where it ran.
- [x] compose-raven: `GraphLink.waypoints: List<Offset>`, changed in place (not a new link), with a
      foundation test.
- [x] One commit on `compose-raven` for Raven, the bindings regenerated, the reference updated,
      spec section 11's change 40; [`../../api-coverage.md`](../../api-coverage.md) in step.
- [x] The upstream proposal filed on hold.

## Resolution

Built on 2026-12-09, in commit `eced3953`.

- **`Rnode_graph_set_link_waypoints`, `Rnode_graph_get_link_waypoints`** in `raven_tools.h`. A
  link keeps up to 16 points in itself (no allocation, so its removal frees nothing more);
  `rvn_ng_path_through` builds its path through them wherever a link's path is made (drawing,
  picking, drawing in, the flow's pulses, the ghost of a link going away). The header defines no
  constant for the 16, as no header of Raven's defines a number; the comment says it. A path holds
  72 pieces now (10 before), room for the corners of 16 points.
- **Shapes**: Step runs square through the points, each a lane and the height it leaves it at;
  Straight goes from point to point sharp, Angled and Bezier with corners rounded (16). The swing a
  Bezier link has isn't applied to one with points.
- **Test**: `test_node_graph_link_waypoints` in `tests/test_tools.c`: the points read back (and
  cut to `max`); a Step link picked on each of its runs through two lanes and not where it ran; a
  node moved, the last lane still meeting the input square; none again, the plain shape; too many,
  none given and no such link, errors. All 108 C tests pass; the bindings regenerated (`--check`
  clean); the reference gains the two functions.
- **compose-raven**: `GraphLink.waypoints: List<Offset>`, given to Raven when it changes, the link
  kept (`aLinksWaypointsChangeInPlace` in `NodeGraphTest`); more than 16 is a layout warning and
  none. The getter is never mapped (`tools/never-mapped.txt`). Coverage: 1,159 of 1,767, all of
  the usable API.

- **Fixed after** (2026-12-09): a Step link's last point at the input's height gave the path the
  same point twice, and a corner beside a run of no length had no room to round, so every corner
  after the first was square. The points are reduced to the corners before the path is made
  (repeated points, and points along a straight run, dropped).

Spec section 11's change 40. Upstream proposal: [Propose NodeGraph link waypoints upstream](../on-hold/0430-propose-nodegraph-link-waypoints-upstream.md), on hold.
