---
status: closed
---

# Maps: MapView over upstream's raster map

Bind upstream's raster MapView as `MapView(tiles, state, markers, onMarkerClick, ...)` in
`compose-raven-map`. Spec: [8: Maps](../../spec.md#maps-phase-5) and section 12. Planned in [Maps: raster tiles beside the vector map](0250-maps-raster-tiles-beside-the-vector-map.md).

**Depends on:** [Maps: VectorMapView](0273-maps-vectormapview.md).

## Deliverables

- [x] `MapView(tiles, modifier, state, markers, onMarkerClick, attribution, zoomRange, tileSize, cacheSize)` over `Rmap_view_*`, tiles asked for through `TileSource` (set, failed, cancelled), on `Dispatchers.Default`.
- [x] `TileSource.files(pathTemplate)` over `Rmap_view_set_tile_path`.
- [x] `MapViewState` and `rememberMapViewState`: latitude, longitude and zoom following the view callback; `animateTo`, `latLonToScreen`, `screenToLatLon`, `cacheUsage()`.
- [x] `MapMarker` and the markers' list diffed by key; `onMarkerClick`.
- [x] Headless tests: tiles asked for and cancelled, a failed tile, markers added, moved and removed, a click, the view followed, `animateTo` returning.
- [x] The XML translator's `<MapView>` and `<Marker>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the MapView row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui's `MapBinding.kt`**: `MapViewChanged` and `MapMarkerClicked`. Their callbacks
  (`onMapViewChanged`, `onMapMarkerClicked`) are internal API, so a test sends them as Raven would,
  as 0269 did for the web view.
- **compose-raven-map's `Tiles.kt`**: `TileSource` moves here from the vector map's file, with
  `TileSource.files(pathTemplate, minZoom, maxZoom)` (`{z}`, `{x}`, `{y}` and `{-y}`). The tile
  loader is now shared: each map gives it a `TileTarget` of its own calls.
- **`MapView.kt`**:
  - `MapView` with every parameter of the spec. A `TileSource.files` becomes Raven's
    `Rmap_view_set_tile_path`; any other source goes through the loader, its tile and cancel
    callbacks, and the answers `Rmap_view_set_tile_data` and `_set_tile_failed`. A null tile, or
    one outside the source's zooms, is failed, so the coarser one stays shown.
  - `MapViewState(latitude, longitude, zoom)` and `rememberMapViewState`, written by the app and
    by Raven's view callback.
  - `animateTo` waits for that callback, which Raven sends as a flight lands, or at once with
    animations off. Before the map is shown, it jumps there.
  - `latLonToScreen` (an `Offset`) and `screenToLatLon` (a new `LatLon`), null before the map is
    shown; `cacheUsage()`.
  - `MapMarker(key, latitude, longitude, label, color)`. Markers are diffed by key: removed, moved,
    relabelled, recoloured, added, and made again when the colour goes back to unspecified. A click
    gives its key.
- **The vector map** now uses the shared loader; its 5 tests pass as before.
- **`MapViewTest`** (6) checks:
  - tiles asked for and shown, with the cache in use;
  - tiles cancelled after a move away, and a failing source's tile failed;
  - zoom 2 never asked of a source that stops at 1; `TileSource.files` as Raven's tile path, and
    back;
  - markers by key: two, a click giving Rome's key, the list changed (Paris gone, Oslo added, Rome
    kept with its id), then none;
  - the state moving the map, Raven's move moving the state, and a place and its point agreeing;
  - `animateTo` returning once the flight lands, and jumping when not shown.
- **The XML translator**: `<MapView>`, `<Map>` and `<TileMap>` become `MapView(...)`:
  - the camera as `rememberMapViewState`;
  - `<Marker>`s as a remembered list keyed by order;
  - `TilePath` as `TileSource.files`, or else a TODO and an empty source;
  - `MinZoom`/`MaxZoom` as `zoomRange`, with `TileSize` and `Attribution`.

  Raven's `examples/map` translates with its 16 markers, and `samples/xml-examples` now depends on
  `compose-raven-map` for it.
- **`api-coverage.md`**: the MapView row built; 744 of 1,709 functions (43%), 52 of 58 widget
  types. Left out: `set_tile` (RGBA pixels; PNG and JPEG bytes stand for it), `clear_tiles`, the
  tile states and the getters.
