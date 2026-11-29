---
status: open
---

# Vector map: XML

Upstream's MapView has XML: `<MapView Latitude Longitude Zoom MinZoom MaxZoom TilePath TileSize
Attribution OnChanged>` with `<Marker Latitude Longitude Label Color/>` children, and
compose-raven's XML translator turns it into `MapView(...)`. The fork's vector map has none:
`VectorMap` has no `set_attribute` or `xml_child`. Since
[Vector map: features from upstream's MapView](archive/0271-vector-map-features-from-upstreams-mapview.md)
it has the same camera, markers, attribution and tiles from files, so all of these could take the
same attributes. What it needs first is a style, which is a design question of its own: a
`Style` attribute naming a MapLibre style JSON file (resolved as `TilePath` is, by
`rvn_xml_resolve_path`), and perhaps `Sprite` for its sheet. Decide that, then add the XML to
Raven's vector map and `<VectorMap>` to the translator.
