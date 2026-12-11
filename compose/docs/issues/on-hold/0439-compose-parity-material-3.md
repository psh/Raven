---
status: on-hold
wayfinder: grilling
parent: 0431
blocked_by: [0432, 0434]
assignee: null
---

# Compose parity: Material 3

> **On hold (2026-12-10).** The aim for now is a familiar Compose experience in compose-raven's own vocabulary, not a bridge to Material; Material 3 waits until that is in place.

## Question

Whether compose-raven offers Material 3's vocabulary, and how. The yardstick finds it mostly the theme: `MaterialTheme.colorScheme` and `.typography` reach 15% and 12% of files, no component over 4%; so the first decision is how `MaterialTheme`'s colour roles and fifteen type roles (and Material 2's `colors`) map onto `RavenTheme` and compose-raven's eight-role `Typography`, then the components by reach (`IconButton`, `HorizontalDivider(thickness)`, `TopAppBar`, `Snackbar`, `Card`, `Surface(tonalElevation, onClick)`, `DropdownMenuItem`). Possibly an opt-in `compose-raven-material3` module building `MaterialTheme` (`colorScheme`, `typography`, `shapes`) over `RavenTheme`, and the components real code uses most (the yardstick's count): `Scaffold`, `TopAppBar`, `Card`, `ListItem`, `AlertDialog`, `IconButton`, `FloatingActionButton`, chips, `Badge`, `NavigationBar` and `NavigationRail`, `SearchBar`, `SegmentedButton`, `RangeSlider`, `TriStateCheckbox`, `CircularProgressIndicator`, `ExposedDropdownMenuBox`, `OutlinedTextField`. Which are Raven's widgets restyled and which compositions of compose-raven's own, how close to Material's look (Raven's themes, not Material's), and which (bottom sheets, pull to refresh, swipe to dismiss) are left out on the desktop. Material 3's long tail comes with it when it comes off hold: chips, floating action buttons, the navigation rail, bottom sheets and swipe to dismiss, moved here from the map's fog on 2026-12-10. From [Compose parity](../maps/0431-compose-parity.md).
