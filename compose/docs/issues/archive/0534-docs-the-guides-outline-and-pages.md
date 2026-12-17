---
status: closed
wayfinder: grilling
parent: 0528
blocked_by: [0533]
assignee: paul
---

# Docs: the guide's outline and pages

From [compose-raven documentation](../0528-compose-raven-documentation.md).

## Question

Turn the map's first outline into the site's navigation: the pages and their order, each page's job
in a sentence, where each lives under `compose/docs/`, and which existing text each draws on
(`compose/README.md`, `spec.md`, `mcp.md`, `layout.md`, `material-icons.md`, the samples). The
[layers page prototype](archive/0533-docs-prototype-the-layers-page.md) settles the vocabulary first.

## Resolution

Resolved 2026-12-16 by grilling, with the user.

- **The navigation**, one folder per section under `compose/docs/guide/`, one markdown file per page:
  - **Home** (`index.md`): what compose-raven is and why, a minimal `hello` app, where to go next.
  - **Get started** (`get-started/`): Getting started (the local route, a first window); The layers;
    Coming from Raven (C and XML users, the XML translator).
  - **Concepts** (`concepts/`): Applications and windows; State and the UI thread; Composables and
    Raven widgets.
  - **Building UIs** (`building-uis/`): Components (the catalogue); Layout and modifiers; Theming and
    glass; Resources and icons.
  - **Testing** (`testing.md`).
  - **Optional modules** (`modules/`): Navigation (Navigation 3, Decompose, Circuit, Voyager); Maps;
    Lottie; OpenGL and Vulkan; Raven MCP.
  - **Reference** (`reference/`): Differences from Compose; Samples; the API reference (Dokka, `api/`).
- **Differences from Compose moves** out of `spec.md` section 12 into the guide, as its single source.
  Rows link to guide pages or the API reference, never into the spec, and the rule that a row comes
  out when its gap closes moves with it. Section 12 becomes a pointer.
- **The README** becomes the contributors' document: the pitch out, a link to the site in; Building,
  the samples, the tests and "Writing the docs" stay. "Testing an app" moves to the Testing page.
- **Internal, never linked from the guide**: `spec.md`, `roadmap.md`, `api-coverage.md`,
  `material-icons.md`, `agent-skills.md`, `layout.md`, `compose-parity-sample-requirements.md`, the
  ADRs and the tracker. The guide draws facts from them. `mcp.md` splits: its usage goes to the Raven
  MCP page, its design stays.
- **The component catalogue** gets its own ticket:
  [Docs: the component catalogue](../0538-docs-the-component-catalogue.md).
- **Samples** starts as a list (what each shows, its modules, its `launch-*` command), without
  screenshots: [Docs: screenshots of the samples](../0540-docs-screenshots-of-the-samples.md).
- **The API reference's fog** became [Docs: the API reference's KDoc and module pages](../0539-docs-the-api-references-kdoc-and-module-pages.md).
- **Build tickets**, each built after [Docs: the site build](../0535-docs-the-site-build.md);
  Home and Get started, and Differences and Samples, first:
  [Docs: Home and Get started](../0541-docs-home-and-get-started.md),
  [Docs: Concepts](../0542-docs-concepts.md),
  [Docs: Building UIs](../0543-docs-building-uis.md),
  [Docs: Testing](../0544-docs-testing.md),
  [Docs: Optional modules](../0545-docs-optional-modules.md),
  [Docs: Differences from Compose and Samples](../0546-docs-differences-from-compose-and-samples.md),
  [Docs: the README for contributors](../0547-docs-the-readme-for-contributors.md) (after Testing).
