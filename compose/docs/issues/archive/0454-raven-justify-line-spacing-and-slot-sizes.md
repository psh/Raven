---
status: closed
---

# Raven: justify, line spacing and slot sizes

Make [spec section 11, change 41](../../spec.md#11-required-raven-changes) on `compose-raven`: a panel's justify, a wrap box's line spacing and line alignment, and three slot settings (a fraction of the panel, a loose fill, a child left out of measuring). They give compose-raven Compose's arrangements, `FlowRow`'s, `fillMax*(fraction)`, `weight(fill = false)` and `matchParentSize` ([Layout, arrangements and sizes](../../spec.md#layout-arrangements-and-sizes-compose-parity)), and a lazy list's `contentPadding` and `fillParentMax*` ([Scrolling and lazy lists](../../spec.md#scrolling-and-lazy-lists-compose-parity), which added a ScrollBox's content padding and its fraction of the viewport). **Every new setting defaults to what Raven does now**, so no existing layout, XML document or binding changes. From [Compose parity: layout, arrangements and sizes](0433-compose-parity-layout-arrangements-and-sizes.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
typedef enum RJustify {
	R_JUSTIFY_START,          /* the default: packed at the start, as now */
	R_JUSTIFY_CENTER,
	R_JUSTIFY_END,
	R_JUSTIFY_SPACE_BETWEEN,
	R_JUSTIFY_SPACE_AROUND,
	R_JUSTIFY_SPACE_EVENLY,
} RJustify;

/** @brief Where the room the fill slots leave goes: VBox, HBox, and each line of a WrapBox. Start and end follow the right-to-left mirror. */
RAVEN_API void Rpanel_set_justify(Rid panel, RJustify justify);

/** @brief The gap between a WrapBox's lines; negative (the default) is its spacing. */
RAVEN_API void Rwrap_box_set_line_spacing(Rid box, float spacing);
/** @brief Where an item shorter than its line sits in it. Default: R_VALIGN_TOP. */
RAVEN_API void Rwrap_box_set_line_alignment(Rid box, RVAlign align);

/** @brief The child that fraction of its panel's inner width and height; 0 (the default) for none. VBox, HBox, Overlay; in a ScrollBox, of its viewport. */
RAVEN_API void Rslot_set_fraction(Rid child, float width, float height);
/** @brief R_TRUE: a fill slot at most its share, otherwise its child's desired size, the rest going to the justify. Default R_FALSE. VBox, HBox. */
RAVEN_API void Rslot_set_fill_loose(Rid child, int loose);
/** @brief R_FALSE: the child is left out of its panel's measuring and takes the panel's size. Default R_TRUE. Overlay. */
RAVEN_API void Rslot_set_measured(Rid child, int measured);

/** @brief Room around a ScrollBox's content that scrolls with it, counted in the offset range and in Rscroll_box_scroll_to_end; 0 by default. */
RAVEN_API void Rscroll_box_set_content_padding(Rid box, float left, float top, float right, float bottom);
```

## Deliverables

- [x] The functions above in `raven_layout.h` and `raven_widget.h`, made in `src/widgets/box_panel.c`, `wrap_box.c`, `overlay.c` and `scroll_box.c`; with an error for a panel that doesn't take one, as `Rpanel_set_spacing` gives.
- [x] XML attributes for each (`justify`, `lineSpacing`, `lineAlignment`, `contentPadding`, and the slot's `fraction`, `fillLoose`, `measured`), and the inspector showing them.
- [x] C tests: each justify with and without fill slots and spacing, under right-to-left; a wrap box's lines spaced, aligned and justified; fractions in each panel; a loose fill smaller than its share; an unmeasured overlay child; a ScrollBox's content padding scrolled through and to its end, and a fraction of its viewport; and the defaults leaving every existing layout test as it was.
- [x] The bindings regenerated, and the reference's entries.
- [x] One commit on `compose-raven` (`94d4aad3`); its hash in spec section 11, change 41.
- [x] [Propose justify, line spacing and slot sizes upstream](../on-hold/0455-propose-justify-line-spacing-and-slot-sizes-upstream.md) stays on hold.

## As built

- As designed, plus `Rpanel_get_justify`. VBox and HBox have a struct of their own now (`rvn_box_panel_t`, the spaced panel and a justify); the WrapBox keeps its justify, line spacing and line alignment in its own struct, and flows a line at a time so each line is justified and aligned.
- **Fraction** is resolved in `rvn_widget_arrange_slot`, against the parent's size or a ScrollBox's viewport (`rvn_scroll_box_viewport`): the child's size on that axis, aligned in its area as a desired size is (Fill: from the start). Along a VBox's or HBox's axis it takes its room as an auto slot does, before the fill slots share the rest.
- **Loose fill**: the slot's share capped by its child's desired size; with the default justify the room left is simply empty after the children.
- **Measured**: honoured by the default measure, which an Overlay uses; the child is still measured (its alignment needs its size).
- **Content padding**: the ScrollBox's content (and its scrollbars' range) includes it; the children are placed inside it, narrower across by its sides.
- The XML attributes are PascalCase, as all of Raven's are (`Justify`, `LineSpacing`, `LineAlignment`, `ContentPadding`, `Slot.Fraction`, `Slot.FillLoose`, `Slot.Measured`), not the camelCase the deliverable wrote.
- Errors: `R_ERROR_INVALID_OPERATION` for a panel without a justify, `R_ERROR_INVALID_ENUM` for a value that isn't one.
- Tests in `test_layout`: every justify on an HBox with and without spacing and fill slots, under right-to-left and on a VBox; a loose fill under and over its share; a wrap box's line spacing, each line alignment, justified lines and right-to-left; fractions in an HBox, a VBox, an Overlay and a ScrollBox's viewport; an unmeasured Overlay child; content padding scrolled to its end; and the XML. All 108 C tests pass, every existing layout test unchanged. Commit `94d4aad3`.
