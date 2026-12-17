---
status: closed
wayfinder: grilling
parent: 0528
blocked_by: []
assignee: paul
---

# Docs: the component catalogue

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

How the guide's **Components** page (Building UIs) is made and kept in step: written by hand, generated
from the code (KDoc, the binding layer's widget descriptors), or a sample per composable. What each
entry shows: the composable, its Compose equivalent, the Raven widget under it, a picture, a link into
the API reference. How it is grouped, and how a new composable gets its entry. Placed by [Docs: the guide's outline and pages](0534-docs-the-guides-outline-and-pages.md).

## Resolution

Resolved 2026-12-16 by grilling, with the user.

- **Written by hand**: one page, `compose/docs/guide/building-uis/components.md`, of grouped tables.
  **A build check** fails when a public composable in a public module is missing from the page (or
  the page names one that no longer exists), so it stays in step without a generator.
- **An entry** is one row: the composable, linked to its API reference page; its **Compose
  equivalent**, or "Raven only" (`CodeEditor`, `TreeTable`, `NodeGraph`, `DiffView` and the like); the
  **Raven widget** under it; and **one sentence**. Pictures come later, once
  [Docs: screenshots of the samples](0540-docs-screenshots-of-the-samples.md) settles how they're
  captured.
- **Grouped by what a reader looks for**, not by build phase: Layout and containers; Text and input;
  Buttons and toggles; Lists, tables and trees; Menus, tabs and toolbars; Dialogs and popups;
  Pickers; Charts and indicators; Documents and media; Desktop; Images and drawing. A last group lists
  the optional modules' composables, each linking to its module's page.
- **Spec section 8 stays** in the spec as the design record. The catalogue draws facts from it but
  never links to it; it is a different document, not a copy.
- About 130 public composables at the time (about 110 in foundation, 14 in ui, a handful in the
  optional modules), over 45 Raven widget types.
- **Build ticket filed**: [Docs: the component catalogue page](../0548-docs-the-component-catalogue-page.md).
