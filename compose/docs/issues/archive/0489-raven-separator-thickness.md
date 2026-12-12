---
status: closed
---

# Raven: separator thickness

Make [spec section 11, change 47](../../spec.md#11-required-raven-changes) on `compose-raven`: a separator's line at a given thickness. It gives compose-raven `HorizontalDivider(thickness)` and `VerticalDivider(thickness)` ([Dividers and Surface](../../spec.md#dividers-and-surface-compose-parity)), the largest restricted gap left (3.8% of files). **Nothing changes by default** (1). From [Compose parity: dividers and Surface](0486-compose-parity-dividers-and-surface.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
/** @brief The line's thickness, measured and painted, centred in the widget. Default 1. */
RAVEN_API void Rseparator_set_thickness(Rid separator, float thickness);
```

## Deliverables

- [x] `Rseparator_set_thickness` in `raven_controls.h`, made in `src/widgets/progress_bar.c`'s separator, with the XML attribute `thickness`.
- [x] C tests: a 4-unit line measured and painted in each orientation, 1 drawing exactly as before.
- [x] The bindings regenerated, and the reference's entry.
- [x] One commit on `compose-raven`; its hash in spec section 11, change 47.
- [x] [Propose separator thickness upstream](../on-hold/0490-propose-separator-thickness-upstream.md) stays on hold.

## As built

- **The API**: `Rseparator_set_thickness` in `raven_controls.h`, as planned, made in `progress_bar.c`'s separator.
  - The line is measured its thickness across and one unit along, and painted centred.
  - At 1, the default, it measures 1 by 1 and paints exactly as before; the goldens are unchanged.
  - A thickness that isn't positive (0, negative, NaN) is an `R_ERROR_INVALID_VALUE` and leaves it as it was.
  - Turning a separator now re-measures it, since its size follows its orientation.
- **XML and the inspector**: the XML attribute is `Thickness`, following Raven's capitalised attribute names, in the schema and the XML docs. The inspector shows it when it isn't 1.
- **C tests**: `test_separator` (new, 25 checks) reads the painted rectangles through a recording backend. It covers:
  - 1 by default in each orientation;
  - 4 units in each, measured and painted centred;
  - the thickness following a turn;
  - back to 1;
  - the errors;
  - the XML attribute.

  The whole C suite passes (109; `test_pdf` skipped).
- **Bindings and docs**: the bindings are regenerated, and the reference has the entry and the index.
- **Commit**: `6892a8bb` on `compose-raven`, its hash in spec section 11, change 47. The [upstream proposal](../on-hold/0490-propose-separator-thickness-upstream.md) stays on hold.
