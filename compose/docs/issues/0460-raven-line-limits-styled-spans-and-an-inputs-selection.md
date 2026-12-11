---
status: open
---

# Raven: line limits, styled spans and an input's selection

Make [spec section 11, change 42](../spec.md#11-required-raven-changes) on `compose-raven`: a label's line limit and overflow, styled spans on a label, and a text input's selection. They give compose-raven `Text(maxLines, overflow)`, `AnnotatedString`, `TextFieldValue` and `TextFieldState` ([Text](../spec.md#text-compose-parity)). **Every new setting defaults to what Raven does now**, so no existing label, input, XML document or binding changes. From [Compose parity: text](archive/0436-compose-parity-text.md), on [Compose parity](maps/0431-compose-parity.md).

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

- [ ] The functions above in `raven_controls.h`, made in `src/widgets/label.c`, `markdown.c` (its runs taking any colour, size and font, and the spans laid out through them) and `text_input.c`.
- [ ] XML attributes for the line limit and overflow (`maxLines`, `overflow`); spans and selection are API only.
- [ ] C tests: a label cut to its lines with and without an ellipsis, wrapped and not, plain and Markdown, under right-to-left; spans of each kind, overlapping a wrap, a link clicked; a selection set, read, kept across `Rtext_input_set_text` when it still fits, and the callback on a caret move; the defaults leaving every existing label and input test as it was.
- [ ] The bindings regenerated, and the reference's entries.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 42.
- [ ] [Propose line limits, styled spans and an input's selection upstream](on-hold/0461-propose-line-limits-styled-spans-and-an-inputs-selection-upstream.md) stays on hold.
