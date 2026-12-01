---
status: open
---

# Vector map: one tile source seam

The goal: Raven's core never needs HTTP, or any other networking, to load tiles. The vector map's
header already says "the map knows nothing of the network". The application hands it the bytes of
each tile through the tile source (`Rvector_map_set_tile_source`, then `Rvector_map_set_tile_data`
or `Rvector_map_set_tile_failed`), and that seam keeps the network out. HTTP belongs on the far
side of it ([0316](0316-maps-http-tile-source.md)).

`Rvector_map_set_tile_path`, added in
[0271](archive/0271-vector-map-features-from-upstreams-mapview.md), reads tiles from files. It is
worth having: each file is read in the same worker job that decodes it, with one hop and no copy.
The UI thread never handles the bytes, and every binding gets it for the cost of one string. But
it goes around the seam rather than through it. In `src/widgets/map.c`, `tile_path` appears in:

- `rvn_map_queue`: cancels are skipped when there is a path, and each message has a `file` flag;
- `rvn_map_dispatch`: a separate branch for file requests;
- `rvn_map_ready`: the check `!map->request && !map->tile_path`;
- `rvn_map_arrival_t.path`: the prepare job reads a file first when it is set;
- `rvn_map_read_tile`: a second way into the worker, only for files;
- `Rvector_map_set_tile_path`: forgets the tiles of the other source.

In Kotlin, `MapView` and `VectorMapView` both test `source is FileTiles`.

## The change

Make both setters install a source behind one internal struct with two shapes. The public C API
and the bindings stay as they are.

```c
typedef struct rvn_map_source_t {
    /* async: asked on the UI thread, answered later through set_tile_data / set_tile_failed */
    RVectorMapTileRequestCallback request;
    RVectorMapTileCancelCallback  cancel;
    /* sync: called on a worker inside the prepare job; NULL bytes: no tile there */
    int  (*read)(void* self, int z, int x, int y, uint8_t** bytes, size_t* length);
    void (*free)(void* self);
    void* self;
} rvn_map_source_t;
```

- `Rvector_map_set_tile_source` installs an async source from the application's callbacks.
- `Rvector_map_set_tile_path` installs the built-in file reader. Its `self` is the template, and
  `rvn_map_tile_file` (the `{z}`, `{x}`, `{y}`, `{-y}` expansion) moves into it.
- The core asks one question. If the source has `read`, it starts the prepare job with the source
  attached. If not, it queues a request. The `file` flag, `arrival.path`, `rvn_map_read_tile` and
  the `tile_path` checks in `ready` and `queue` go. Changing the source becomes "free the old
  source and forget the tiles", in one place.
- Kotlin: an internal hook, such as `internal interface NativeTileSource { fun install(...) }`,
  that `FileTiles` implements. Each map asks whether the source installs itself, rather than
  testing for `FileTiles`. `TileSource.files(...)` stays as it is publicly.

## Rules this keeps

1. **Core never fetches.** `Rvector_map_set_tile_path` keeps refusing `"://"`, and its header
   comment says this is a rule, not a limitation. The map does not use the download code in
   `src/core/fs.c`, and the tile source docs say so.
2. **The sync shape stays internal.** It is only for local, dependency-free readers that ship with
   core: files now, perhaps MBTiles or PMTiles later. If it were public, blocking HTTP would be
   plugged into Raven's workers, and Python's GIL, Lua, Node and Kotlin/Native would each need
   callbacks on foreign threads.

## Done when

- `test_tile_path` in `tests/test_vector_map.c` and `VectorMapViewTest` pass unchanged. They
  describe the behaviour, not how it is built.
- `map.c` has no `tile_path` checks outside the file reader and its setter and getter.
- Neither map has an `is FileTiles` check.

## Out of scope

`src/widgets/map_view.c`, upstream's raster map, has its own `tile_path` beside its request
callback. Changing it is an upstream change, so it would be on hold
([no external releases](ISSUES-FORMAT.md#status-values)). The Kotlin hook covers `MapView`'s side
as it stands.
