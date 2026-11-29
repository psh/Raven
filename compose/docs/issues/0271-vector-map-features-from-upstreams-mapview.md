---
status: open
---

# Vector map: features from upstream's MapView

Upstream's raster MapView (`Rmap_view_*`) has features the fork's vector map widget lacks. Compare
the two, and add to the vector map, in Raven's C and in compose-raven's vector map composable,
those that port over easily, so the two maps offer the same things where their tiles allow.
Found while deciding [Maps: raster tiles beside the vector map](archive/0250-maps-raster-tiles-beside-the-vector-map.md).

## The comparison to start from

| | Upstream's MapView (raster) | The fork's vector map |
|---|---|---|
| Camera | centre, zoom, zoom range, a view changed callback | the same, and a tile zoom range |
| Animated moves | `Rmap_view_animate_to` | none |
| Markers | added, moved, labelled, coloured, removed, cleared, clicked | none |
| Screen and map coordinates | `Rmap_view_latlon_to_screen`, `_screen_to_latlon` | none |
| Tiles | from the app (a callback, set data or failed, cancelled) or from files by a path template | from the app (a tile source, data or failed) |
| Cache | a size and its usage | a capacity, and frame stats |
| Tile states | per tile (`Rmap_view_get_tile_state`) | counts in the stats |
| Attribution | set and get | set |
| Styling, labels, icons | none (raster) | MapLibre style, labels, sprites |

The table is a first reading of the two headers, to be checked against them.

## The comparison, checked

Checked on 2026-11-28 against `include/raven/raven_controls.h` (the vector map at its MAP section,
upstream's MapView at MAP VIEW) and `src/widgets/map.c` / `src/widgets/map_view.c`. The first
reading holds up, but it misses the getters, `clear_tiles`, the interaction and XML, and the cache
row is only half right.

| Upstream's MapView has | The vector map has | Ports easily? | Why, or how |
|---|---|---|---|
| `animate_to` (a glide; at once with animations off) | nothing | yes | The camera is stepped in paint, as the raster's `rvn_map_step` does. Each step moves the labels as a drag does, and they are placed again once the camera rests. The camera callback fires when the flight ends |
| `screen_to_latlon`, `latlon_to_screen` | nothing | yes | Arithmetic on the centre and the world's size. Of the world's copies, the one nearest the middle |
| Markers: added, removed, cleared, counted, moved, labelled, coloured, clicked | nothing | yes | Drawn over the symbol layers and kept out of their collision, as MapLibre's markers are, in the raster's pin and label. A click needs a press that doesn't move, and a finger on a pin clicks it. They are accessible as buttons, as the raster's are |
| `set_tile_path`, `get_tile_path` (files read on a worker) | nothing (compose-raven reads them in Kotlin) | yes | The same template, `{z}`, `{x}`, `{y}`, `{-y}`, read in the worker job that prepares the tile. A missing file is no tile there, not a tile that failed: a failed tile is asked for again every 10 seconds |
| `clear_tiles` | only inside (a new style forgets the tiles) | yes | Exposed |
| `get_tile_state` | counts in the stats | yes | Its states as upstream's `RMapTileState` |
| `get_zoom_range`, `get_attribution` | the setters | yes | Getters |
| Tiles from the app: a callback, a cancel callback, data or failed | a tile source, data or failed | already there | The same thing in another shape |
| `set_tile` (RGBA pixels) | none | no | Vector tiles are MVT bytes, not pixels |
| `set_tile_size` | 512, fixed | no | MapLibre styles' zoom stops are written for tiles of 512 units: another size would shift every zoom-dependent paint value |
| `set_cache_size` (bytes), `get_cache_usage` | `set_tile_capacity` (tiles), `memory_bytes` in the stats | the usage, in compose-raven; the size, no | A byte budget would be a second eviction rule beside the count, which stands for it |
| A view changed callback with the centre and zoom, which also fires the widget's action | a camera changed callback, without them | no change | The same role: compose-raven reads the camera back |
| `Rmap_view_create` | `Rwidget_create(R_WIDGET_VECTOR_MAP)` | no change | Not a feature |
| Focus, + / - and the arrows, a double click to zoom (out with Shift), a glide when flung, whole zooms animated by the wheel | a drag, a fractional wheel, a trackpad, a pinch | yes, except the wheel | Small additions once flights are stepped. The vector map keeps its fractional wheel, as MapLibre has it |
| XML: `<MapView>` with its attributes and `<Marker>` children | no XML | no: a ticket of its own | It needs a style read from a file, a design question of its own |
| none | styles, sprites, labels, stats, a tile zoom range | the vector map's own | Raster tiles aren't styled |

Left alone: upstream's `set_zoom` holds the zoom within the range, while the vector map's range
bounds only the user, as its header says.

The plan: a commit each for flights, coordinates, markers, tiles from files, the getters and tile
store, and the interaction, each with its documentation, a test in `tests/test_vector_map.c`, the
bindings regenerated and the reference's vector map section (new). Then compose-raven's
`VectorMapView` binds them as `MapView` does: `animateTo`, `latLonToScreen`, `screenToLatLon` and
`cacheUsage()` on its state, `markers` and `onMarkerClick` (one marker mirror shared by the two maps),
and `TileSource.files` read by Raven.

## Deliverables

- [x] The comparison checked and completed against both headers, recorded here: each feature the vector map lacks, whether it ports easily, and why not where it doesn't (labels collide with markers, say).
- [ ] For each that ports easily (likely animated moves, markers with clicks, coordinate conversion, tiles from files): the C function in the vector map, its documentation, a C test, the bindings regenerated and the reference updated, in one commit each on `compose-raven`.
- [ ] compose-raven's vector map composable binding them, in the same shape the raster `MapView` composable takes for them.
- [ ] `api-coverage.md` updated.
