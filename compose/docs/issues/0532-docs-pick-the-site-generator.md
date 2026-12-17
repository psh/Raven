---
status: in-progress
wayfinder: grilling
parent: 0528
blocked_by: [0529, 0530]
assignee: paul
---

# Docs: pick the site generator

From [compose-raven documentation](0528-compose-raven-documentation.md).

## Question

Which generator builds compose-raven's site, given the findings of
[Docs: a site generator for markdown and Dokka](archive/0529-docs-a-site-generator-for-markdown-and-dokka.md)
and [Docs: Dokka across compose-raven's modules](archive/0530-docs-dokka-across-compose-ravens-modules.md):
where its configuration lives, how the guide and Dokka's output are put together into one site, and
how a writer previews the site locally.

Also settle, from the Dokka findings: whether the extended icons stay in the reference (they make it
314 MB and every page loads an 8.1 MB navigation file) or get a page of their own, and whether the
deploy runs on Linux (no `compose-raven-voyager`) or macOS.
