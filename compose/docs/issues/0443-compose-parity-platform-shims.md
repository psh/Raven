---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: platform shims

## Question

How compose-raven offers small platform calls common code makes: `isSystemInDarkTheme` (from Raven's system theme), `rememberWindowState(width, height)`, the suspending `getString` and `getPluralString` outside composition and `Res.readBytes`, and Compose's suspending `Clipboard` with `ClipEntry` beside today's `ClipboardManager` of strings (section 12). Each is small; the decisions are their shapes where Raven differs. From [Compose parity](0431-compose-parity.md), proposed by [Compose parity: a yardstick](archive/0432-compose-parity-a-yardstick.md).
