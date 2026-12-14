# Material Icons drawables

The core set of Google's Material Icons, which compose-raven bundles as `Icons.<Style>.<Name>`: 49
names in five styles, 245 Android vector drawables. The `raven.compose-icons` plugin bakes them into
Kotlin when this module is built. Nothing is downloaded at build time.

- **Source**: [`google/material-design-icons`](https://github.com/google/material-design-icons) at
  `10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7`. They are byte for byte the files androidx generated
  `material-icons-core` 1.7.8 from.
- **License**: Apache License 2.0, in [`LICENSE`](LICENSE), copied from the same commit. The files
  are unmodified; only their folders and names differ.
- **Layout**: `<style>/<stem>.xml` here comes from
  `android/<category>/<stem>/<folder>/black/res/drawable/<prefix>_<stem>_24.xml` there.

| Here | `<folder>` | `<prefix>` |
|---|---|---|
| `filled/` | `materialicons` | `baseline` |
| `outlined/` | `materialiconsoutlined` | `outline` |
| `rounded/` | `materialiconsround` | `round` |
| `sharp/` | `materialiconssharp` | `sharp` |
| `twotone/` | `materialiconstwotone` | `twotone` |

| Stem | `<category>` |
|---|---|
| `account_box` | `action` |
| `account_circle` | `action` |
| `add_circle` | `content` |
| `add` | `content` |
| `arrow_back` | `navigation` |
| `arrow_drop_down` | `navigation` |
| `arrow_forward` | `navigation` |
| `build` | `action` |
| `call` | `communication` |
| `check_circle` | `action` |
| `check` | `navigation` |
| `clear` | `content` |
| `close` | `navigation` |
| `create` | `content` |
| `date_range` | `action` |
| `delete` | `action` |
| `done` | `action` |
| `edit` | `image` |
| `email` | `communication` |
| `exit_to_app` | `action` |
| `face` | `action` |
| `favorite_border` | `action` |
| `favorite` | `action` |
| `home` | `action` |
| `info` | `action` |
| `keyboard_arrow_down` | `hardware` |
| `keyboard_arrow_left` | `hardware` |
| `keyboard_arrow_right` | `hardware` |
| `keyboard_arrow_up` | `hardware` |
| `list` | `action` |
| `location_on` | `communication` |
| `lock` | `action` |
| `mail_outline` | `communication` |
| `menu` | `navigation` |
| `more_vert` | `navigation` |
| `notifications` | `social` |
| `person` | `social` |
| `phone` | `communication` |
| `place` | `maps` |
| `play_arrow` | `av` |
| `refresh` | `navigation` |
| `search` | `action` |
| `send` | `content` |
| `settings` | `action` |
| `share` | `social` |
| `shopping_cart` | `action` |
| `star` | `toggle` |
| `thumb_up` | `action` |
| `warning` | `alert` |
