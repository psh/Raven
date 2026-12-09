---
status: closed
---

# Coverage: clipboard

`LocalClipboardManager` has text. Filed from the [ceiling count](../api-coverage.md#ceiling).

3 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Clipboard

- `Rclipboard_set_html`: Copies one content in two formats: `html` for the programs that paste formatting (word processors, chat, mail) and `text` for the others (editors, terminals). Each program takes the format it prefers. Where the window sy.
- `Rclipboard_set_image`: Copies a picture: RGBA8 pixels, straight alpha, rows `stride` bytes apart (0: width 4). It goes on the clipboard as image/png (and as the bitmaps of the system), so that image editors, documents and mail paste it. @retur.
- `Rclipboard_set_data`: Replaces what the clipboard holds with one content in several formats (RDataItem): each program pastes the one it prefers. @return R_TRUE when every format was put on the clipboard; R_FALSE when some could not be (a wind.

Proposed: HTML, images and raw data by type, with the getters they bring, on the clipboard manager; Compose's own `ClipboardManager` has no HTML, so it is an extension.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. All 3 functions bound. 5 getters were used that the ceiling had counted as not
needed: `Rclipboard_has_text`, `_has_data`, `_get_data`, `_has_image` and `_get_image`. Raw
coverage 1,142 to 1,150 (65%); of the usable API, 1,150 of 1,157 (99%).

**Bound** (compose-raven-ui), as members of `ClipboardManager`. Compose's interface has no HTML,
so they are compose-raven's. Each has a default that goes through the text, so an app's or a
test's own manager still needs only `setText` and `getText`.

- `setHtml(text, html)` (`Rclipboard_set_html`).
- `setData(List<MimeData>): Boolean` (`Rclipboard_set_data`), with `getData(mimeType)` and
  `hasData(mimeType)`.
- `setImage(RgbaImage): Boolean` (`Rclipboard_set_image`), with `getImage()` and `hasImage()`.
  Raven puts the picture on the clipboard as `image/png`.
- `hasText()` is now `Rclipboard_has_text`, which doesn't read the clipboard: iOS asks the user
  before a read.

`RgbaImage(width, height, rgba)` is new in `raven.compose.ui.graphics`. It replaces 0425's
`DragImage` (renamed, no other change), so the clipboard and a drag's picture share one pixels
type; the drag keeps its 4096-pixel limit as a check of its own. `MimeData` is the one 0425 added,
and the code that hands it to Raven (`withDataItems`) is shared.

Compose's newer suspending `Clipboard` and `ClipEntry` aren't followed: Raven's clipboard calls
return at once.

**Sample**: none fits. No sample uses the clipboard manager.

**Docs**: `spec.md`'s `LocalClipboardManager` entry.

**Tests**:

- **`ClipboardFormatsTest`** (ui): 5. Raven's headless window system keeps every format it is
  given.
  - HTML goes on the clipboard with its text.
  - A content goes in several formats, and each is read back.
  - A picture goes as `image/png` and comes back the same.
  - `hasText` follows the clipboard.
  - An app's own manager carries what its text can.
- **`DragOutTest`** follows the rename and checks the drag's limit.
- **Suites**: compose-raven-ui 170, foundation 630, xml 77, mcp 10; the board sample's 6.
