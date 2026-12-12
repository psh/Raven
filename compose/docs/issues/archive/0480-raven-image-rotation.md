---
status: closed
---

# Raven: image rotation

Make [spec section 11, change 45](../../spec.md#11-required-raven-changes) on `compose-raven`: an image widget's picture turned by an angle about an origin, drawn with the existing `Rdraw_image_rotated`. It gives compose-raven `Modifier.rotate` and `rotationZ` on `Image` and `Icon` ([Rotation](../../spec.md#rotation-compose-parity)). **Nothing changes by default** (0 degrees). From [Compose parity: rotation](0446-compose-parity-rotation.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
/** @brief The picture turned clockwise by `degrees` about its origin; layout and hit-testing stay unturned. Default 0. */
RAVEN_API void Rimage_set_rotation(Rid image, float degrees);
/** @brief The point it turns about, as fractions of the widget's size. Default 0.5, 0.5. */
RAVEN_API void Rimage_set_rotation_origin(Rid image, float x, float y);
```

## Deliverables

- [x] The two functions, in `src/widgets/image.c`, honouring the image's fit, corner radius and tint (masks included, so a tinted icon turns), and drawn again each frame the angle changes without a new layout.
- [x] The XML attributes `rotation` and `rotationOrigin`.
- [x] C tests: an angle and an origin drawn (headless pixels), a turned mask keeping its tint, 0 drawing exactly as before.
- [x] The bindings regenerated, and the reference's entries.
- [x] One commit on `compose-raven`; its hash in spec section 11, change 45.
- [x] [Propose image rotation upstream](../on-hold/0481-propose-image-rotation-upstream.md) stays on hold.

## As built

- **The API**: `Rimage_set_rotation` and `Rimage_set_rotation_origin` in `raven_controls.h`, made in `image.c`.
  - A turned picture keeps its fit: the fitted rectangle's centre is turned about the origin, and the picture about that centre.
  - It is drawn by `rvn_paint_image_turned`, which `Rdraw_image_rotated` now also uses. That function asks for an SVG's resolution as the unturned path does, so a turned icon isn't blurred.
  - The tint applies as before, masks included.
  - **The corner radius is not drawn while the picture is turned**: the turned quad is a glyph's, with no rounded corners. The painter's rounded clip still applies.
  - A new angle or origin repaints without a layout.
  - A non-finite value is an `R_ERROR_INVALID_VALUE`, and leaves the angle as it was.
- **XML**: `Rotation` and `RotationOrigin` (Raven's capitalised attribute names), in the schema and the XML docs.
- **Metal**: `ui.metal` had no counterpart of `ui.vert`'s turn of a rotated glyph quad. `Rdraw_image_rotated` drew unturned on Metal, found by this ticket's test. It is ported line for line, and the generated header is regenerated. WebGL's shader already had it.
- **C tests**: `test_render`'s `test_image_rotation`, run on Vulkan and on Metal, checks:
  - each quarter of a four-colour texture after a quarter turn;
  - a turn about the top-left corner swinging the picture out of its place;
  - 0 drawing as before;
  - a tinted picture turned an eighth, keeping its tint and leaving its corners bare;
  - the errors.

  The whole C suite passes (109; `test_pdf` skipped), goldens included.
- **Bindings and docs**: the bindings are regenerated, and the reference has the entries and the index.
- **Commit**: `3ade13ad` on `compose-raven`, its hash in spec section 11, change 45. The [upstream proposal](../on-hold/0481-propose-image-rotation-upstream.md) stays on hold.
