---
status: closed
---

# Maps: VectorMapView

Rename `compose-raven-map`'s vector `MapView` to `VectorMapView`, with `VectorMapViewState` and
`rememberVectorMapViewState`, freeing `MapView` for upstream's raster map. Spec:
[8: Maps](../../spec.md#maps-phase-5). Planned in [Maps: raster tiles beside the vector map](0250-maps-raster-tiles-beside-the-vector-map.md).

**Depends on:** [Raven: the vector map's own names](0272-raven-the-vector-maps-own-names.md).

## Deliverables

- [x] `VectorMapView`, `VectorMapViewState` and `rememberVectorMapViewState`, over the renamed C API; `MapStyle`, `TileSource` and `MapStats` keep their names.
- [x] `MapViewTest` renamed and passing; `spikes/maps` and anything else using the vector map moved over.
- [x] No `MapView` left in `compose-raven-map` until the raster one is built.

## Resolution

Built on 2026-11-28.

- **compose-raven-map**: `MapView.kt` is `VectorMapView.kt`, with `VectorMapView`,
  `VectorMapViewState` and `rememberVectorMapViewState`; its widget is named "VectorMapView" in
  warnings. `MapStyle`, `TileSource` and `MapStats` keep their names. It already ran over 0272's
  `Rvector_map_*`.
- **ui**: the internal event `MapCameraChanged` is `VectorMapCameraChanged`, as the raster map's
  view callback comes next.
- **`VectorMapViewTest`** (5) passes. `spikes/maps` (its screen, `Main.kt` and build comments) is
  moved over and compiles. The module's build comment, and the on-hold proposal 0144, name the
  vector map's composable and event.
- **No `MapView`** is left in `compose-raven-map`; 0274 brings the raster one.
