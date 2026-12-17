---
status: closed
wayfinder: grilling
parent: 0528
blocked_by: []
assignee: paul
---

# Docs: the API reference's KDoc and module pages

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

What the API reference must say before it counts as done, from the numbers in
[Docs: Dokka across compose-raven's modules](0530-docs-dokka-across-compose-ravens-modules.md):

- **KDoc gaps**: how far the 1,427 undocumented public declarations are filled (1,008 constructor
  properties without `@property`, 183 overrides, 112 types, 124 functions), in what order (map,
  navigation3, xml and vulkan are below half), and whether `reportUndocumented` or a threshold
  guards it afterwards.
- **Broken KDoc links**: the 190 that render as plain text.
- **Module pages**: what each of the 17 public modules' `Module.md` says, and the reference's landing
  page.

## Resolution

Resolved 2026-12-16 by grilling, with the user.

- **Exempt from the count**: overrides (`equals`, `hashCode`, `toString`, and interface members, which
  inherit their parent's KDoc), companion objects, and the icon getters (an icon's name is its
  documentation, as upstream treats it). Everything else public counts: about 1,240 to fill.
- **Constructor properties**: the class text that already describes them is **converted to
  `@property` tags**, not rewritten, so each shows on its own row and the count reflects what is
  really missing.
- **The bar**: a module is done at 100% of its non-exempt declarations with no broken KDoc links.
- **The guard, a per-module ratchet**: when a module reaches the bar, Dokka's `reportUndocumented` and
  `failOnWarning` are turned on for it, so it can't slip. Unfinished modules stay unguarded, so the
  reference deploys before every module is done.
- **Order, by what readers use most**: `compose-raven-foundation`, then `compose-raven-ui` (together
  1,186 of the gaps), then the test modules, then the optional modules.
- **Module pages**: each public module's `Module.md` (headed `# Module <name>`) has a paragraph on what
  it is, its dependency line, 3 to 5 links to its main entry points, and a link to its guide page. The
  reference's landing page groups the modules (core, testing, optional modules, Raven MCP) and links
  back to the guide.
- **Build tickets**, each built after [Docs: the site build](../0535-docs-the-site-build.md):
  [API: module pages and the landing page](../0549-api-module-pages-and-the-landing-page.md),
  [API: KDoc for foundation](../0550-api-kdoc-for-foundation.md),
  [API: KDoc for ui](../0551-api-kdoc-for-ui.md),
  [API: KDoc for the other modules](../0552-api-kdoc-for-the-other-modules.md).
