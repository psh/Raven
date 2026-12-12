---
status: closed
---

# Platform shims: strings, clipboard and keyboard

Build `getString` and `getPluralString` outside composition, Compose's `Clipboard` and `ClipEntry`, and a no-op `LocalSoftwareKeyboardController`, as [Platform shims](../../spec.md#platform-shims-compose-parity) designs them. The yardstick finds `getString` in 1.0% of files, `ClipEntry` 0.7%, `LocalClipboard` and `LocalSoftwareKeyboardController` 0.5%. No Raven change. From [Compose parity: platform shims](0443-compose-parity-platform-shims.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `suspend fun getString(res: StringResource, vararg formatArgs)` and `getPluralString(res: PluralStringResource, quantity, vararg formatArgs)` in Compose's resources package, over the strings `stringResource` reads, in the current `RavenLocale`; tests in two languages.
- [x] `Clipboard` (`suspend getClipEntry()`, `setClipEntry(entry)`, `nativeClipboard` as Raven's) and `LocalClipboard`; `ClipEntry` with `ClipEntry.withPlainText(text)` and `getPlainText()`, and HTML and MIME forms over the existing `ClipboardManager` calls. `ClipboardManager.setText(AnnotatedString)` and an `AnnotatedString` `getText`, as plain text, once [Text: maxLines, AnnotatedString and em](0462-text-maxlines-annotatedstring-and-em.md) has built `AnnotatedString`.
- [x] `LocalSoftwareKeyboardController` providing `SoftwareKeyboardController` whose `show()` and `hide()` do nothing.
- [x] Spec section 12: the row "`ClipboardManager` takes and returns `String`…" rewritten; rows in for `getStringArray` and `ClipEntry(Transferable)` not offered.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **`getString` and `getPluralString`** are in `ui.res`, where `stringResource` is (Compose's resources package maps there). They suspend as Compose's and read Raven's tables (`Rtr`, `Rtr_plural`) in the current language.
- **`Clipboard`** (`getClipEntry`, `setClipEntry`, `nativeClipboard`) and `LocalClipboard`, provided by every window over the window's `ClipboardManager`, so it shares the clipboard text fields use. `NativeClipboard` is that `ClipboardManager`.
- **`ClipEntry`** holds `MimeData`.
  - `withPlainText` (Compose Multiplatform's common form, the corpora's) and `withHtml`, or a list of formats.
  - `getPlainText()`.
  - Written as text, as text with HTML, or as Raven's formats.
- **`ClipboardManager.setText(AnnotatedString)`** takes the plain text. `getText()` still returns a `String`: Kotlin can't overload on the return type, and the corpora never read the clipboard through `ClipboardManager` (section 12).
- **`SoftwareKeyboardController`** and `LocalSoftwareKeyboardController`: `show()` and `hide()` do nothing, as desktop Compose's.
- **Section 12**: the `ClipboardManager` row is rewritten; `getStringArray`, `ClipEntry(Transferable)` and `asAwtTransferable` are not offered.
- **Tests**:
  - The resources sample's `getStringReadsOutsideCompositionInTheCurrentLanguage`: English and French, a fallback to English, and plurals.
  - `ClipboardFormatsTest` gains 4: plain text there and back, HTML and other formats kept and emptied, an `AnnotatedString` as text, and the keyboard controller.
  - The full run: 1,332 tests, none failing.
- **Yardstick**: `getString`, `getPluralString`, `ClipEntry`, `LocalClipboard` and `LocalSoftwareKeyboardController` are present; files with any gap 45.7% → 43.7%.
