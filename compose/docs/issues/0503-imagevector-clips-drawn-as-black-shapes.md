---
status: open
---

# ImageVector clips drawn as black shapes

`toSvg` writes a group's clip as `<clipPath><path/></clipPath>` with `clip-path="url(#…)"`. Raven's
nanosvg reads neither: it draws the clip's path as a black shape and ignores the clip. So a clipped
`ImageVector` gains a black block in its colour texture. Its `currentColor` mask is then no longer
all `currentColor`, so `Icon` draws it black instead of in its tint. `VectorSvgTest` checks only the
text, so nothing catches it. Found by
[Icons: what Raven's SVG reader takes and costs](archive/0498-icons-what-ravens-svg-reader-takes-and-costs.md)
(the harness parsed 2 shapes for 1). The fix is to flatten or drop clips when writing, and to add a
test that a texture is drawn from a clipped vector.
