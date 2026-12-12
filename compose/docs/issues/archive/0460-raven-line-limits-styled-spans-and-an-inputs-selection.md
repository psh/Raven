---
status: closed
---

# Raven: line limits, styled spans and an input's selection

Make [spec section 11, change 42](../../spec.md#11-required-raven-changes) on `compose-raven`: a label's line limit and overflow, styled spans on a label, and a text input's selection. They give compose-raven `Text(maxLines, overflow)`, `AnnotatedString`, `TextFieldValue` and `TextFieldState` ([Text](../../spec.md#text-compose-parity)). **Every new setting defaults to what Raven does now**, so no existing label, input, XML document or binding changes. From [Compose parity: text](0436-compose-parity-text.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
typedef enum RTextOverflow { R_TEXT_OVERFLOW_CLIP, R_TEXT_OVERFLOW_ELLIPSIS, R_TEXT_OVERFLOW_VISIBLE } RTextOverflow;

/** @brief At most `lines` lines (0, the default: no limit); plain, Markdown and spanned text. */
RAVEN_API void Rlabel_set_max_lines(Rid label, int lines);
/** @brief What a label does with text past its lines or its width. Default: R_TEXT_OVERFLOW_CLIP, as now. */
RAVEN_API void Rlabel_set_overflow(Rid label, RTextOverflow overflow);

typedef struct RTextSpan {
	int start, end;          /* UTF-8 byte range of the label's text */
	Ruint color, background; /* 0: the label's own */
	float size;              /* 0: the label's own */
	Rid font;                /* 0: the label's own */
	Ruint flags;             /* R_SPAN_BOLD, _ITALIC, _UNDERLINE, _LINE_THROUGH */
	const char* link;        /* NULL: none; else given to the link callback */
} RTextSpan;
/** @brief Styled ranges of a plain label's text (count 0, the default: none). Copied. */
RAVEN_API void Rlabel_set_spans(Rid label, const RTextSpan* spans, int count);

/** @brief The selection, in characters; the caret where start == end. */
RAVEN_API void Rtext_input_get_selection(Rid input, int* start, int* end);
RAVEN_API void Rtext_input_set_selection(Rid input, int start, int end);
typedef void (*RTextInputSelectionCallback)(Rid input, int start, int end, void* user_data);
/** @brief Called when the selection or caret moves without the text changing. NULL (the default): none. */
RAVEN_API void Rtext_input_set_selection_callback(Rid input, RTextInputSelectionCallback callback, void* user_data);
```

## Deliverables

- [x] The functions above in `raven_controls.h`, made in `src/widgets/label.c`, `markdown.c` (its runs taking any colour, size and font, and the spans laid out through them) and `text_input.c`.
- [x] XML attributes for the line limit and overflow (`maxLines`, `overflow`); spans and selection are API only.
- [x] C tests: a label cut to its lines with and without an ellipsis, wrapped and not, plain and Markdown, under right-to-left; spans of each kind, overlapping a wrap, a link clicked; a selection set, read, kept across `Rtext_input_set_text` when it still fits, and the callback on a caret move; the defaults leaving every existing label and input test as it was.
- [x] The bindings regenerated, and the reference's entries.
- [x] One commit on `compose-raven` (`4414d30c`); its hash in spec section 11, change 42.
- [x] [Propose line limits, styled spans and an input's selection upstream](../on-hold/0461-propose-line-limits-styled-spans-and-an-inputs-selection-upstream.md) stays on hold.

## As built

- **Line limits** on plain labels count and paint their lines up to the limit. On Markdown and styled labels, Markdown paints its runs up to the line limit (`rvn_md_paint_ex`), and the label measures the height of those lines (`rvn_md_height_of_lines`). With `R_TEXT_OVERFLOW_ELLIPSIS`, the last line shown (when more follow), and any line wider than the label, is cut and ends with "…". `R_TEXT_OVERFLOW_VISIBLE` stops the label cutting its text at its bounds. Getters `Rlabel_get_max_lines` and `Rlabel_get_overflow` were added.
- **Styled spans** are laid out through Markdown, as planned: `rvn_md_from_spans` makes one paragraph of the plain text, broken at each '\n', cut at every span boundary, each piece taking the spans over it (a later span's fields over an earlier one's). Markdown's spans and runs gained a colour, a background, a size, a font and an underline. A span-made paragraph is **tight**: no air between lines and no per-line rounding, so a styled label is exactly as tall as the same plain label (checked). Its lines are aligned as the label's are, and changing the alignment lays it out again. Links are clicked as Markdown's are.
- **Packed colours** are `0xRRGGBBAA`, as Raven's `#RRGGBBAA` text.
- **The selection** is in characters (Unicode code points) of the UTF-8 text, from the anchor to the caret, so it can run backwards. The callback fires after an event that moved the selection or caret without changing the text; `Rtext_input_set_selection` calls none.
- **Not done, deliberately**: the selection is not kept across `Rtext_input_set_text`, which still puts the caret at the end. Changing it would change a default, against the rule that Raven's defaults stay. compose-raven sets the text, then the selection.
- Tests in `test_markdown`: `test_line_limits` (plain wrapped and not, Markdown, ellipsis, right-to-left, visible, XML, errors), `test_spans` (styles leaving the height alone, a span's link clicked, a size growing its line, text set keeping spans, wrapped, centred and cut, none again), and `test_input_selection` (characters against bytes, backwards, the callback on caret moves and not on typing or a set). All 108 C tests pass. Commit `4414d30c`.
