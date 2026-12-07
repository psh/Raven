---
status: closed
---

# Vector map: XML

Upstream's MapView has XML: `<MapView Latitude Longitude Zoom MinZoom MaxZoom TilePath TileSize
Attribution OnChanged>` with `<Marker Latitude Longitude Label Color/>` children, and
compose-raven's XML translator turns it into `MapView(...)`. The fork's vector map has none:
`VectorMap` has no `set_attribute` or `xml_child`. Since
[Vector map: features from upstream's MapView](0271-vector-map-features-from-upstreams-mapview.md)
it has the same camera, markers, attribution and tiles from files, so all of these could take the
same attributes. What it needs first is a style, which is a design question of its own: a
`Style` attribute naming a MapLibre style JSON file (resolved as `TilePath` is, by
`rvn_xml_resolve_path`), and perhaps `Sprite` for its sheet. Decide that, then add the XML to
Raven's vector map and `<VectorMap>` to the translator.

## Settled when started (2026-12-07)

Grilled with Paul:

- **`Style="file.json"`**: a file path, resolved as `TilePath` is (`rvn_xml_resolve_path`), read
  and given to `Rvector_map_set_style_json`. The JSON isn't written inline.
- **`Source`** names the vector source, and holds whichever of `Style` and `Source` comes first.
- **`Sprite="base"`** reads `base@2x.json` and `.png`, else `base.json` and `.png`. The style's own
  `"sprite"` (a URL in OpenFreeMap's Liberty) isn't followed.
- **The other attributes are `MapView`'s** where the vector map has the same thing:
  - `Latitude`/`Lat`, `Longitude`/`Lon`/`Lng`, `Zoom`, `MinZoom`, `MaxZoom`, `TilePath`,
    `Attribution`, `OnChanged`;
  - `<Marker Latitude Longitude Label Color/>`;
  - not `TileSize`;
  - plus `MinTileZoom` and `MaxTileZoom`, for the tiles' zoom range.
- **A file that can't be read or parsed** fails its attribute, so Raven warns naming it, and the
  map keeps what it had.
- **`<VectorMap>` only**: `Map` is already `MapView`'s alias.
- **compose-raven**:
  - `MapStyle.files(style, source, sprite)` reads embedded files first, then the resource root,
    and throws for a file it can't read.
  - `TileSource.files` resolves a relative path against the resource root too. It used the
    working directory, unlike every other path the XML names.
  - Tiles stay files on disk, since Raven reads them itself.
- **Live reload of the style file** is out of scope.
- **Found while building it, and settled the same day**: `Ris_idle` didn't wait for a vector map's
  tiles. So `raven_preview` of a `<VectorMap>` showed its markers on an empty map. Tiles in
  Raven's own hands now count, but not tiles it waits for from the application.

## Resolution

Done on 2026-12-07.

- **Raven** (`src/widgets/map.c`):
  - **`set_attribute` and `xml_child`** for the vector map, as settled. `Source` and the style read
    from `Style` are kept on the widget, so `Source` applies whatever the attribute order.
  - **Bad files**: a file that can't be read is reported as `R_ERROR_FILE_NOT_FOUND`, naming the
    path written and the path resolved. A style that isn't valid JSON is reported by
    `Rvector_map_set_style_json`.
  - **`OnChanged`**: the camera callback now also fires the widget's action.
  - **Schema**: `<VectorMap>` has its entry in `xml_schema.c`, with `Style` and `Sprite` as files.
- **Idle**:
  - **The count**: the vector map counts the tiles in Raven's own hands: from when the bytes are
    handed in, or a file is read, until the prepared tile lands. `Ris_idle` is false while any
    are in flight, which `Ris_idle`'s comment now says.
  - **What doesn't count**: a tile asked of the application and not yet answered, since an app's
    source may never answer.
  - **The effect**: `Rwait_idle`, `raven_preview`, `Rwindow_save_preview` and the harnesses' waits
    now show the map drawn. A preview of the test's document shows the style's labels, an icon
    from the sprite, the marker and the attribution. Before, it showed only the marker and the
    attribution.
- **Tests** (`test_xml` in `test_vector_map`): a document in a temporary folder, with the style,
  sprite and tile named relative to it. It checks:
  - every attribute, read back;
  - two markers;
  - the tile drawn after `Rwait_idle` alone (2 labels, 1 icon);
  - `OnChanged` from an arrow key;
  - `Source` given before `Style` choosing a source with no layers, then cleared;
  - warnings for a missing style, a missing sprite and broken JSON.

  Each new behaviour was shown red by taking it out: `Style`, `OnChanged`, and the idle check.
  Raven's 108 tests pass, with the bindings regenerated for the comment.
- **compose-raven**:
  - **`MapStyle.files`** in compose-raven-map reads through Raven (`Rfile_read`), so embedded files
    come first. It finds them through `resolveResourcePath`, a new opt-in helper in compose-raven-ui
    that resolves against the running host's resource root, or `resources/` before one runs.
  - **`TileSource.files`** resolves relative templates the same way, for both maps and for its
    own `tile()`.
  - **Tests**: the style and sprite read from embedded files (`@2x` first, else 1x), the missing
    ones throwing with their names, and a relative tile path landing in the resource root.
- **The translator**:
  - **`<VectorMap>`** becomes `VectorMapView` with a remembered `MapStyle.files(...)`,
    `TileSource.files(path, minTileZoom, maxTileZoom)`, the camera state, markers (a helper now
    shared with `<MapView>`), attribution and zoom range.
  - **Without a `Style`**: a TODO, an empty style and a warning.
  - **Tests**: compose-raven-xml 77, compose-raven-map 18 and compose-raven-test 16, all pass.
- **Docs**: the spec's maps section (`MapStyle.files`, path resolution, the translation).
  `api-coverage.md` is unchanged at 994: `Rfile_read` was already counted.
- **Not here**: reloading a map's style when its file changes on disk.
