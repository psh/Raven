---
status: open
---

# Text: maxLines, AnnotatedString and em

Build the label half of [Text](../spec.md#text-compose-parity): `Text(maxLines, overflow)` with `TextOverflow`, `AnnotatedString` with its builders, `SpanStyle`, `TextDecoration` and `LinkAnnotation`, and `em` units. The yardstick finds `maxLines`/`overflow` in 3.4% of files, the area's largest gap, `SpanStyle` in 2.4%, `AnnotatedString` in 1.9%. Built after [Raven: line limits, styled spans and an input's selection](archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md). From [Compose parity: text](archive/0436-compose-parity-text.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Text(maxLines = Int.MAX_VALUE, overflow = TextOverflow.Clip)` and `TextOverflow` (`Clip`, `Ellipsis`, `Visible`, and `StartEllipsis`/`MiddleEllipsis` only if Raven made them), on `Text` and `MarkdownText`.
- [ ] `AnnotatedString` (`text`, `spanStyles`, `subSequence`, `plus`), `AnnotatedString.Builder`, `buildAnnotatedString`, `withStyle`, `pushStyle`/`pop`, `append`, `addStyle`, `SpanStyle`, `TextDecoration` (`Underline`, `LineThrough`, `combine`), `LinkAnnotation.Url`/`Clickable` with `withLink` and `TextLinkStyles`, in Compose's packages.
- [ ] `Text(text: AnnotatedString, …)` giving the spans to `Rlabel_set_spans`, the `TextStyle`'s and `color` as the label's own; links to their listener, else `LocalUriHandler`. `Text(textDecoration)` and `TextStyle(textDecoration)` as one span over the text.
- [ ] `TextUnit.em` and `Number.em`, resolved against the inherited size (`LocalTextStyle`, else the theme's base size) in `Text`, `TextStyle` and `SpanStyle`.
- [ ] Spec section 12: the row "No `AnnotatedString` or spans; `MarkdownText` for formatted text" out; rows in for `ParagraphStyle`, `lineHeight` and `letterSpacing`, `InlineTextContent`, `onTextLayout`, `TextAutoSize`, `minLines` and `TextAlign.Justify` not offered.
- [ ] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, these out of the gaps, and how the corpora use it (a corpus file with `maxLines`/`Ellipsis` and one building an `AnnotatedString`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
