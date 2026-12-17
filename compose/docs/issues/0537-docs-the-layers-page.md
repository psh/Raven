---
status: open
---

# Docs: the layers page

Write the guide's layers page as [Docs: prototype the layers page](archive/0533-docs-prototype-the-layers-page.md)
settled (variant D on the branch `prototype/0533-layers-page`), on
[compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after
[Docs: the site build](archive/0535-docs-the-site-build.md) and
[Docs: the guide's outline and pages](archive/0534-docs-the-guides-outline-and-pages.md), which places the
page at `compose/docs/guide/get-started/layers.md`.

## Deliverables

- [ ] The page, in variant D's order: the opening and legend, the two-stack diagram, Layer by layer,
      What this means for your code, Your build file (tabs), Why the swap: who draws (the two
      diagrams side by side), What you give up and what you get, Further reading. Facts checked
      against the code and `libs.versions.toml` as of writing (runtime version, modules, targets).
- [ ] The two diagrams as **PNG files, light and dark**, checked in beside the page, so they read
      the same on GitHub and on the site. A `<picture>` with `prefers-color-scheme` sources picks the
      scheme on GitHub. Each has alt text that carries its content, since the text is no longer
      searchable.
- [ ] The diagrams' sources checked in (the stacks' HTML and CSS, the Mermaid), and a script that
      regenerates the PNGs from them with Playwright, as the prototype's `render-diagrams.mjs` does.
      A short note says when to run it.
- [ ] "Your build file" uses the planned `io.github.psh` coordinates, marked as planned and pointing
      to Getting started for the route that works today.

## Checks

- The page builds in strict mode, and every link resolves.
- In GitHub's file view the diagrams show as images, in the viewer's scheme.
- The PNGs regenerate unchanged from their sources.
