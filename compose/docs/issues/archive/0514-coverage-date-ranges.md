---
status: closed
---

# Coverage: date ranges

Raven 0.3.1's DatePicker chooses a range of two dates (`R_DATE_SELECTION_RANGE`), shows several
months, limits a range's length and offers presets ("Last 7 days"). `DatePicker` binds one date;
add the range.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](0509-merge-raven-0-3-1-into-compose-raven.md).

14 functions (`Rdate_picker_*`, in `raven_controls.h`): `set_selection_mode`,
`get_selection_mode`, `set_selection`, `get_selection`, `clear_selection`,
`get_selection_instants`, `set_selection_callback`, `set_month_count`, `get_month_count`,
`set_selection_limits`, `set_placeholder`, `add_preset`, `clear_presets`, `get_preset_count`.

Proposed: `DateRangePicker(range: ClosedRange<LocalDate>?, onRangeChange, modifier, months = 1,
minDays, maxDays, presets: List<DatePreset>, placeholder, …)` beside `DatePicker`, sharing its
`range` (allowed dates), first day of week and format; the instants written off as kotlinx-datetime
converts them, as 0416 did for the single picker.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be (a range chosen in two clicks,
      limits, a preset, cleared).
- [x] A sample shows it only where an existing sample already fits (`samples/components`). (None does: see the resolution.)
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header row, the totals and
      the ceiling.

## Resolution

Built on 2026-12-13.

- **`DateRangePicker(selection, onSelectionChange, modifier, enabled, range, firstDayOfWeek, format,
  months = 2, minDays, maxDays, presets, placeholder, state)`** beside `DatePicker`, over the same
  widget in its range mode (`Rdate_picker_set_selection_mode`, set once, first). `selection` is a
  `ClosedRange<LocalDate>?`, controlled: the user's range (two clicks, or a preset;
  `Rdate_picker_set_selection_callback`) calls `onSelectionChange`, and one the app doesn't take
  reverts; null clears it, and the field draws `placeholder` (null: Raven's). `months` is 1 to 3,
  `minDays` and `maxDays` Raven's limits (`set_selection_limits`), `presets` a list of
  `DatePreset(label, range)` (`clear_presets`, then `add_preset` each). `range`, `firstDayOfWeek`,
  `format` and `DatePickerState` are `DatePicker`'s.
- The binding packs a range as two dates packed as `DatePickerDate`'s are, since compose-raven-ui
  has no kotlinx-datetime (`DateRangeSelection`, `DateRangeChanged`).
- **Not needed** (`never-mapped.txt`): the getters `get_selection_mode`, `get_month_count` and
  `get_preset_count`. **Written off**: `get_selection_instants`, which kotlinx-datetime converts from
  the dates, as 0416 did for one date's instant.
- **Tests**: `DateRangePickerTest` (4): the app's selection shown as "first – last" and cleared;
  two clicks in the calendar choosing a range (the ends swapped), and a refusal reverting; limits
  refusing 8 days and taking 7, a preset chosen; what Raven can't show throwing. Raven's field has
  no text while there is no range (the placeholder is drawn instead), so the test reads "".
  `DateTimePickersTest` passes unchanged.
- **No sample**: `samples/components` builds cards from code, with no form a range would fit, so
  none was changed.
- `api-coverage.md`: 1,303 of the 1,321 functions a Compose binding can use (99%).
