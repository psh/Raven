---
status: in-progress
wayfinder: grilling
parent: 0528
blocked_by: []
assignee: paul
---

# Docs: the API reference's KDoc and module pages

From [compose-raven documentation](0528-compose-raven-documentation.md).

## Question

What the API reference must say before it counts as done, from the numbers in
[Docs: Dokka across compose-raven's modules](archive/0530-docs-dokka-across-compose-ravens-modules.md):

- **KDoc gaps**: how far the 1,427 undocumented public declarations are filled (1,008 constructor
  properties without `@property`, 183 overrides, 112 types, 124 functions), in what order (map,
  navigation3, xml and vulkan are below half), and whether `reportUndocumented` or a threshold
  guards it afterwards.
- **Broken KDoc links**: the 190 that render as plain text.
- **Module pages**: what each of the 17 public modules' `Module.md` says, and the reference's landing
  page.
