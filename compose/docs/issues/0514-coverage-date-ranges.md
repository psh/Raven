---
status: open
---

# Coverage: date ranges

Raven 0.3.1's DatePicker chooses a range of two dates (`R_DATE_SELECTION_RANGE`), shows several
months, limits a range's length and offers presets ("Last 7 days"). `DatePicker` binds one date;
add the range.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

14 functions (`Rdate_picker_*`, in `raven_controls.h`): `set_selection_mode`,
`get_selection_mode`, `set_selection`, `get_selection`, `clear_selection`,
`get_selection_instants`, `set_selection_callback`, `set_month_count`, `get_month_count`,
`set_selection_limits`, `set_placeholder`, `add_preset`, `clear_presets`, `get_preset_count`.

Proposed: `DateRangePicker(range: ClosedRange<LocalDate>?, onRangeChange, modifier, months = 1,
minDays, maxDays, presets: List<DatePreset>, placeholder, …)` beside `DatePicker`, sharing its
`range` (allowed dates), first day of week and format; the instants written off as kotlinx-datetime
converts them, as 0416 did for the single picker.

## Deliverables

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be (a range chosen in two clicks,
      limits, a preset, cleared).
- [ ] A sample shows it only where an existing sample already fits (`samples/components`).
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header row, the totals and
      the ceiling.
