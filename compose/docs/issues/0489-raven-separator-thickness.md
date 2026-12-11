---
status: open
---

# Raven: separator thickness

Make [spec section 11, change 47](../spec.md#11-required-raven-changes) on `compose-raven`: a separator's line at a given thickness. It gives compose-raven `HorizontalDivider(thickness)` and `VerticalDivider(thickness)` ([Dividers and Surface](../spec.md#dividers-and-surface-compose-parity)), the largest restricted gap left (3.8% of files). **Nothing changes by default** (1). From [Compose parity: dividers and Surface](archive/0486-compose-parity-dividers-and-surface.md), on [Compose parity](maps/0431-compose-parity.md).

## The API

```c
/** @brief The line's thickness, measured and painted, centred in the widget. Default 1. */
RAVEN_API void Rseparator_set_thickness(Rid separator, float thickness);
```

## Deliverables

- [ ] `Rseparator_set_thickness` in `raven_controls.h`, made in `src/widgets/progress_bar.c`'s separator, with the XML attribute `thickness`.
- [ ] C tests: a 4-unit line measured and painted in each orientation, 1 drawing exactly as before.
- [ ] The bindings regenerated, and the reference's entry.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 47.
- [ ] [Propose separator thickness upstream](on-hold/0490-propose-separator-thickness-upstream.md) stays on hold.
