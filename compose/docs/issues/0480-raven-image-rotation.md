---
status: open
---

# Raven: image rotation

Make [spec section 11, change 45](../spec.md#11-required-raven-changes) on `compose-raven`: an image widget's picture turned by an angle about an origin, drawn with the existing `Rdraw_image_rotated`. It gives compose-raven `Modifier.rotate` and `rotationZ` on `Image` and `Icon` ([Rotation](../spec.md#rotation-compose-parity)). **Nothing changes by default** (0 degrees). From [Compose parity: rotation](archive/0446-compose-parity-rotation.md), on [Compose parity](maps/0431-compose-parity.md).

## The API

```c
/** @brief The picture turned clockwise by `degrees` about its origin; layout and hit-testing stay unturned. Default 0. */
RAVEN_API void Rimage_set_rotation(Rid image, float degrees);
/** @brief The point it turns about, as fractions of the widget's size. Default 0.5, 0.5. */
RAVEN_API void Rimage_set_rotation_origin(Rid image, float x, float y);
```

## Deliverables

- [ ] The two functions, in `src/widgets/image.c`, honouring the image's fit, corner radius and tint (masks included, so a tinted icon turns), and drawn again each frame the angle changes without a new layout.
- [ ] The XML attributes `rotation` and `rotationOrigin`.
- [ ] C tests: an angle and an origin drawn (headless pixels), a turned mask keeping its tint, 0 drawing exactly as before.
- [ ] The bindings regenerated, and the reference's entries.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 45.
- [ ] [Propose image rotation upstream](on-hold/0481-propose-image-rotation-upstream.md) stays on hold.
