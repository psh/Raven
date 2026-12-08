---
status: open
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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
