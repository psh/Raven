---
status: closed
---

# Coverage: images and textures

`painterResource` and `Image` cover files; animated images play on their own; SVG only from files.
What is left: playing an animated image under control, textures from memory, async and URL
sources, saving a PNG, measuring text with a Raven font and font fallbacks. Filed from the
[ceiling count](../../api-coverage.md#ceiling). A URL texture is fetched by Raven: whether that fits
[Raven's core fetching nothing](../0316-maps-http-tile-source.md) is settled first.

15 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Animated images

- `Rimage_play`: Plays the animation from the frame it is on (from the first again when it had finished). An Image plays as soon as it is given an animated texture, unless XML says Animate="false".
- `Rimage_pause`: Stops the animation on the frame it is on.
- `Rimage_stop`: Stops the animation and shows its first frame.
- `Rimage_set_frame`: Shows a frame (from 0), playing on from it if it plays.
- `Rimage_set_finished_callback`
- `Rimage_decode_info`: Reads what an image file in memory holds without keeping its pixels: its size, its frames (1 for a still image, more for an animated GIF or APNG) and how many times it plays (0: forever). Thread-safe. Each pointer may be.
- `Rimage_decode_frame`: Decodes one frame of an animated GIF or APNG into tightly packed RGBA8 pixels, composed as it is shown (the frames before it drawn and disposed of). Frame 0 of a still image is the image. Thread-safe. @param delay Receiv.

Proposed: An `AnimatedImageState` (play, pause, stop, frame, `onFinished`) passed to `Image`; decoding a frame for a painter of one frame.

## Textures

- `Rtexture_create_from_file`
- `Rtexture_create_from_svg`: Draws an SVG image (an icon) into a texture, at `scale` pixels per unit of the SVG. The widgets show it at the size the SVG gives, whatever the scale (Rtexture_get_density). * 0 or less: at the size it is shown. It is fi.
- `Rtexture_create_async`: Same as Rtexture_create, decoded on a worker thread. The handle is usable at once; widgets showing it draw nothing until it is ready. The buffer is copied.
- `Rtexture_create_from_url_async`: Downloads an http:// or https:// image and decodes it on a worker thread, as an Image whose Source is a URL does. The handle is usable at once: widgets showing it draw nothing until it is ready (Rtexture_is_ready; a text.
- `Rtexture_uses_current_color`: R_TRUE when the texture is an SVG painted only in currentColor: white where it is painted, tinted with the color of the text by the widgets that show it (see Rtexture_create_from_svg).

Proposed: SVG and image bytes from memory as painters, loaded off the UI thread; tinting with the current colour for icons that ask for it.

## Fonts and saving

- `Rfont_measure_text`: Measures a UTF-8 string, in logical units, at scale 1. @param font R_INVALID_ID uses the theme font. @param size Font size; 0 uses R_METRIC_FONT_SIZE.
- `Rfont_set_fallback`: Font used for the characters missing from `font` (symbols, icons, other scripts). Fallbacks can be chained.
- `Rimage_save_png`: Writes tightly packed RGBA8 pixels to a PNG file: a screenshot of Rwindow_capture, a picture made by the application. Thread-safe. @return R_FALSE when the file cannot be written.

Proposed: Text measured with a Raven font, beside `TextMeasurer`; a fallback chain for a `FontFamily`; `ImageBitmap` saved as PNG.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. The URL question and the shape of saving a PNG were settled with Paul; the
rest follows Compose Multiplatform's names where it has them (`decodeToSvgPainter`,
`imageResource`, `rememberTextMeasurer`). 13 functions bound, 2 written off, and 4 used that the
ceiling had counted as getters (`Rimage_get_frame`, `_get_frame_count`, `_is_playing`, and
`Rimage_set_loop_count`, which `onAnimationFinished` needs, since both example GIFs loop for
ever). Raw coverage 1,081 to 1,098 (62%); of the usable API, 1,098 of 1,158 (95%).

**Bound**:

- **Animated images** (compose-raven-foundation, `ImageFinished` in the binding layer):
  - `AnimatedImageState`, passed to `Image` as `animationState`: `play()`, `pause()`, `stop()`
    and `showFrame(frame)`, with `frame`, `frameCount` and `isPlaying` followed once a frame.
  - `Image(animationLoops, onAnimationFinished)`: null is the file's count, 0 for ever. Raven's
    finished callback is registered only while there is a handler.
  - `ByteArray.decodeImageInfo(): ImageInfo?` (size, frames, loops), with no running Raven, on
    any thread; `ByteArray.decodeToImageBitmap(frame)`.
- **Textures** (compose-raven-ui):
  - `ByteArray.decodeToSvgPainter(scale)`: 0, the default, draws the SVG again at the size shown.
  - `rememberImagePainter(bytes)`: decoded on a worker, as `painterResource` decodes files. The
    texture is freed when the painter leaves the composition.
  - `imageResource(path)` and `imageResource(DrawableResource)`: a file decoded at once into an
    `ImageBitmap` (`Rtexture_create_from_file`), for a `Canvas` or a size read at once.
- **Fonts and saving** (compose-raven-ui):
  - `TextMeasurer.measure(text, style): Size` with `rememberTextMeasurer()`, in logical units.
    `drawText` and it resolve fonts through one `RavenHost.textFont`.
  - `FontFamily(vararg fonts, fallback)`: `Rfont_set_fallback` on the family's regular font, so
    fallbacks chain.
  - `savePng(path, width, height, rgba)`: pixels the app made, as `ImageBitmap(width, height,
    rgba)` takes them. A bitmap is a GPU texture that can't be read back, so it doesn't save
    itself. False when the file can't be written.
- **Sample**: the `resources` sample shows its badge through `imageResource(Res.drawable.badge)`
  too, with its size in pixels.

**Written off**, each counted in [Ceiling](../../api-coverage.md#ceiling):

- **`Rtexture_create_from_url_async`**: networking stays on the app's side, as
  [0316](../0316-maps-http-tile-source.md) settled for tiles. An app fetches the bytes and shows
  them with `rememberImagePainter`.
- **`Rtexture_uses_current_color`**: Raven's widgets tint an SVG painted in `currentColor` with
  their text colour themselves (`decodeToSvgPainter`'s, and `painterResource`'s), so nothing in
  compose-raven branches on it.

**Tests**:

- **`ImagesAndTexturesTest`**: 12, with `spinner.gif` from `examples/animated_images`. Image info with no Raven; a frame decoded; pixels saved and
  read back, and an unwritable path; an SVG at a scale, its `currentColor`; bytes decoded on a
  worker and freed with the painter; `imageResource`, and a file it can't read; text measured;
  a fallback drawing what the font lacks; an animation played, paused and sought; a counted one
  finishing; a negative loop count refused.
- **Font fallback**: Raven draws in Roboto what no font of a chain has, so the test uses the
  Instrument Sans subset, which lacks ± and ½, with the JetBrains Mono subset as its fallback.
- **`ResourcesTest`**: the badge's bitmap size, at the display's density (64 x 64 at 2x).
- **Suites**: compose-raven-foundation 604, ui 158 and xml 77, all passing; the resources
  sample's 4.
