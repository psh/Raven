---
status: open
---

# Platform shims: strings, clipboard and keyboard

Build `getString` and `getPluralString` outside composition, Compose's `Clipboard` and `ClipEntry`, and a no-op `LocalSoftwareKeyboardController`, as [Platform shims](../spec.md#platform-shims-compose-parity) designs them. The yardstick finds `getString` in 1.0% of files, `ClipEntry` 0.7%, `LocalClipboard` and `LocalSoftwareKeyboardController` 0.5%. No Raven change. From [Compose parity: platform shims](archive/0443-compose-parity-platform-shims.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `suspend fun getString(res: StringResource, vararg formatArgs)` and `getPluralString(res: PluralStringResource, quantity, vararg formatArgs)` in Compose's resources package, over the strings `stringResource` reads, in the current `RavenLocale`; tests in two languages.
- [ ] `Clipboard` (`suspend getClipEntry()`, `setClipEntry(entry)`, `nativeClipboard` as Raven's) and `LocalClipboard`; `ClipEntry` with `ClipEntry.withPlainText(text)` and `getPlainText()`, and HTML and MIME forms over the existing `ClipboardManager` calls. `ClipboardManager.setText(AnnotatedString)` and an `AnnotatedString` `getText`, as plain text, once [Text: maxLines, AnnotatedString and em](archive/0462-text-maxlines-annotatedstring-and-em.md) has built `AnnotatedString`.
- [ ] `LocalSoftwareKeyboardController` providing `SoftwareKeyboardController` whose `show()` and `hide()` do nothing.
- [ ] Spec section 12: the row "`ClipboardManager` takes and returns `String`…" rewritten; rows in for `getStringArray` and `ClipEntry(Transferable)` not offered.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
