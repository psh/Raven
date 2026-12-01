---
status: open
---

# Maps: tiles over HTTP, outside Raven's core

Raven's core does not fetch tiles, and must not need to
([0315](0315-vector-map-one-tile-source-seam.md)). Today an app that wants tiles from a server
writes its own `TileSource`. `Tiles.kt` mentions "over HTTP" only in a doc comment, and nothing in
compose fetches tiles. [samples/map](archive/0275-samples-map.md) draws its tiles offline or reads
them from files. Provide HTTP tiles on the application's side of the tile source seam, so they are
easy to use without moving any networking into core.

## The change

`TileSource.http(urlTemplate, ...)` in `compose-raven-map`, built on the existing `TileLoader`.
That loader already runs requests on `Dispatchers.Default`, cancels a tile the map no longer
needs, and reports a thrown exception as a failure (asked again after 10 seconds).

- The same `{z}`, `{x}`, `{y}` and `{-y}` template as `TileSource.files`, with `minZoom` and
  `maxZoom`.
- A 404 (or 204) is a tile there is none of, and `tile` returns null. A network error or 5xx
  throws, so the map asks again later.
- Headers, such as an API key or the `User-Agent` that tile servers' usage policies ask for.
- Cancelling the coroutine cancels the request.
- Works for both maps: vector tiles for `VectorMapView`, PNG or JPEG for `MapView`.

## To decide first

- **The HTTP client.** `compose-raven-map` depends only on `compose-raven-native` today. The
  options are Ktor's client (Curl, Darwin and WinHttp engines), a thin per-platform `expect`/
  `actual` over NSURLSession, libcurl and WinHTTP, or a separate module
  (`compose-raven-map-http`) so the map module gains no dependency. A separate module is the
  likely choice, for the same reason as 0315: the map should not need the network.
- **Caching.** None (the map keeps prepared tiles, `Rvector_map_set_tile_capacity`), or an
  optional disk cache that `TileSource.files` could read back. It could be left for a follow-up.
- **Concurrency.** A cap on requests in flight per host, since tile servers' policies ask for one.

## Later, maybe

A C add-on, such as `raven_tiles_http`, for the other bindings. It would be built only on the
public `Rvector_map_set_tile_source` and `Rvector_map_set_tile_data`, and would show that the seam
needs nothing private. Not part of this ticket.

## Done when

- `TileSource.http` (or its module) exists, with tests against a local HTTP server or a faked
  client: a tile, a 404 as none, an error as a failure, and cancellation.
- `samples/map` can be pointed at a tile server through an environment variable, beside
  `RAVEN_MAP_TILE_DIR`.
- `compose/docs/spec.md`, section 8, mentions it.
