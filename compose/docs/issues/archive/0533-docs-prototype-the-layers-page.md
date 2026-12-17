---
status: closed
wayfinder: prototype
parent: 0528
blocked_by: []
assignee: paul
---

# Docs: prototype the layers page

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

How should the page that compares the layers look and read? It sets the vocabulary every other page
uses, so it comes first.

Make a rough draft, in markdown with a diagram, to react to: Compose Multiplatform's stack (Compose
runtime, compose-ui on Skia, foundation, Material) beside compose-raven's (Compose runtime,
`compose-raven-native`, `compose-raven-ui`, `compose-raven-foundation`, the optional modules, Raven
and its backends), with Kotlin Multiplatform beneath both. Show what is shared (the runtime,
navigation, lifecycle, resources) and what is replaced, and where the reader links out to the Kotlin
and Compose docs. The [glossary](../../../GLOSSARY.md) and [spec](../../spec.md) hold the terms and the
modules.

## Resolution

Resolved 2026-12-16 by prototype, with the user. Four variants were served with Zensical in the
Material look, switchable with `?variant=`. They are on the throwaway branch
`prototype/0533-layers-page` (`compose/docs/prototype-layers/`, run `serve.sh`; never merged):
A, two stacks; B, following a button down; C, your build file swapped; and **D, the user's merge**.

- **The page is variant D**: variant A, then three sections from variant C, then the links.
  1. A's opening paragraph, the colour legend and the **two-stack diagram**: Compose Multiplatform and
     compose-raven side by side, layer for layer, Kotlin Multiplatform across the bottom.
  2. **Layer by layer**: the table, with "Same artifact?".
  3. **What this means for your code**.
  4. **Your build file**, from C: the Compose Multiplatform and compose-raven build files in tabs.
  5. **Why the swap: who draws**, from C: the two "who draws" diagrams laid **side by side**.
  6. **What you give up, and what you get**, from C.
  7. **Further reading**: Kotlin Multiplatform, Compose Multiplatform, the Compose mental model, Raven.
- **Not taken**: B's walk down the stack, and C's keep/swap/drop table. The table may suit Getting
  started or a "Coming from Compose Multiplatform" page; that is for
  [Docs: the guide's outline and pages](0534-docs-the-guides-outline-and-pages.md).
- **Diagrams on GitHub**: neither renders right in GitHub's file view. The two-stack diagram is HTML
  and CSS, so it shows as unstyled boxes. The side-by-side Mermaid diagrams fall one above the other.
  So both diagrams are **PNG files, light and dark**, generated from their sources. The prototype's
  `render-diagrams.mjs` proves the way: Playwright (already in `tests/web`) captures each diagram as
  an element screenshot from the served page, at 2× scale. In the dark scheme the Mermaid diagram is
  re-rendered in dark colours. PNGs are on the branch under `pages/images/`.
- **Vocabulary**: "Shared", "Replaced", "Raven", "Platform" and "Not in compose-raven" are the
  legend's categories. "Compose Multiplatform" and "Kotlin Multiplatform" are used as the glossary
  defines them.
- **Build ticket filed**: [Docs: the layers page](../0537-docs-the-layers-page.md).
