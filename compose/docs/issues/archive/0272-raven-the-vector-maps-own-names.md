---
status: closed
---

# Raven: the vector map's own names

Rename the fork's vector map widget's C API so that upstream's map keeps `Map`: `Rmap_*` to
`Rvector_map_*`, `R_WIDGET_MAP` to `R_WIDGET_VECTOR_MAP`, `RAVEN_WITH_MAP` to
`RAVEN_WITH_VECTOR_MAP`. Spec: [11: change 17](../../spec.md#11-required-raven-changes). Planned in [Maps: raster tiles beside the vector map](0250-maps-raster-tiles-beside-the-vector-map.md).

**Depends on:** [samples/web-view](0270-samples-web-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] The functions, types (`RMapStats` and the others), the widget type and the build option renamed in `raven_controls.h`, `src/widgets/map.c`, `src/map/`, CMake and the docs; the files renamed where their names say map (`tests/test_map.c` to `test_vector_map.c`, `map_benchmark.c`).
- [x] `examples/vector_map`, `bindings/python/map_example.py` and compose-raven's cinterop use moved over; nothing of upstream's MapView touched.
- [x] The C tests and `bindgen.py --check` passing; the bindings regenerated and the reference updated, in one commit on `compose-raven`.
- [x] Spec section 11's change 17 marked made; [Propose the Map widget upstream](../on-hold/0144-propose-the-map-widget-upstream.md) checked against the new names.

## Resolution

Built on 2026-11-28, in commit `6b6bfdf`.

- **Renamed**, word by word so that nothing of upstream's MapView matched:
  - the 15 functions, `Rmap_*` to `Rvector_map_*`;
  - `RMapStats`, `RMapCameraCallback`, `RMapTileRequestCallback` and `RMapTileCancelCallback` to
    `RVectorMap...`;
  - `R_WIDGET_MAP` to `R_WIDGET_VECTOR_MAP`;
  - `RAVEN_WITH_MAP` to `RAVEN_WITH_VECTOR_MAP`, in the three CMake files that read it and the
    library's definitions.

  Upstream's `Rmap_view_*` (43 uses in the header), `RMapTileState`, `RMapTileCallback`,
  `RMapMarkerCallback`, `RMapViewCallback` and `R_WIDGET_MAP_VIEW` are as they were.
- **Files**: `tests/test_map.c` is `test_vector_map.c` (the test `test_vector_map`), and
  `tests/map_benchmark.c` is `vector_map_benchmark.c` (`raven_vector_map_benchmark`). The
  library's own `src/widgets/map.c` and `src/map/` keep their names: they are internal, and the
  spec names only the test and the benchmark.
- **Users moved over**: `examples/vector_map`, `bindings/python/map_example.py`, compose-raven-map's
  `MapView.kt` and its test, ui's `Binding.kt`, and the open tickets 0141 and 0144.
- **Checks**: all 108 C tests pass, `test_vector_map` and upstream's `test_map_view` among them.
  `bindgen.py --check` passes after regenerating (21 files). compose-raven-map's 5 tests pass.
- **The reference** has no vector map section (it was written before the widget came), so there
  was nothing in it to rename.
- **Spec** section 11's change 17 is marked made. 0144 now proposes the widget under its new names,
  with the commit noted.
