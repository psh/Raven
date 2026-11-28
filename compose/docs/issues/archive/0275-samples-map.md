---
status: closed
---

# samples/map

Port Raven's `examples/map`. Spec: [10: samples/map](../../spec.md#samplesmap-phase-5). Planned in [Maps: raster tiles beside the vector map](0250-maps-raster-tiles-beside-the-vector-map.md).

**Depends on:** [Maps: MapView over upstream's raster map](0274-maps-mapview-over-upstreams-raster-map.md).

## Deliverables

- [x] `samples/map`: tiles drawn offline by a Kotlin `TileSource` (or read from files), the cities' markers, World, Europe, Americas and Asia, zoom in and out, a marker's click flying to it, the place and cache usage in a label; `RAVEN_MAP_DEMO`'s tour left out.
- [x] A headless test checking each control.
- [x] No port gaps; the roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28.

- **`samples/map`** (`MapApp`, `MapSample`, `launch-map`):
  - **The tiles**, drawn as the C example draws them: the build writes the path of Raven's
    `examples/map`, and the sample reads `world.h`'s outline from there, rasterizes it into the
    same quarter-degree mask and its blur, and draws each tile with the same noise, colours,
    graticule and z/x/y label.
  - **The handover**: the C example gives Raven RGBA pixels, but a `TileSource` gives an image
    file's bytes. So each tile is written as a PNG (stored deflate, no compression: Raven only
    decodes it), on `Dispatchers.Default`.
  - **Files instead**: `RAVEN_MAP_TILE_DIR` reads tiles through `TileSource.files`, with
    `RAVEN_MAP_ATTRIBUTION` as their credit.
  - **The controls**: the sixteen cities of `map.xml` as markers, a click flying to the city at
    zoom 6 or more; World, Europe, Americas and Asia; − and + to the whole zoom below and above.
    The place in the bar, as the C example writes it.
  - **The status**: four times a second by the frame clock, the tiles asked for and cancelled, as
    the source counts them, and the cache in MB.
  - `RAVEN_MAP_DEMO`'s tour, and `RAVEN_MAP_LAT`/`_LON`/`_ZOOM`, are left out.
- **`MapSampleTest`** (5), in the app's own window:
  - the world read from Raven's `world.h`: Paris on land, the mid-Atlantic and the Caspian not, a
    tile written as a PNG;
  - the sixteen markers, the opening place, a drawn tile decoded and shown by Raven, and the
    status counting;
  - each button flying to its place, + and − one at a time (a click during a flight starts from
    the zoom shown then, as in the C example);
  - Tokyo's marker click flying there;
  - the place and status formats.
- **No port gaps.** The README lists the sample and its launcher, and the roadmap's table marks
  `map` built, with batch eight. `api-coverage.md`'s MapView row names the sample; its numbers
  don't change.
