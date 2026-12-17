---
status: open
---

# API: KDoc for foundation

Fill the API reference's KDoc for `compose-raven-foundation`, as [Docs: the API reference's KDoc and module pages](archive/0539-docs-the-api-references-kdoc-and-module-pages.md) decided, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md).
Exempt: overrides, companion objects, icon getters. Constructor properties: convert the class text
to `@property` tags. Done means 100% of non-exempt declarations and no broken KDoc links (190 across
the build today).

## Deliverables

- [ ] Every non-exempt public declaration of `compose-raven-foundation` has KDoc, and its broken KDoc links are fixed.
- [ ] Comes first: 428 gaps at the Dokka research's count (74% documented).
- [ ] `reportUndocumented` and `failOnWarning` turned on for `compose-raven-foundation` in the `raven.dokka` convention
      plugin, as each module reaches the bar.

## Checks

- `./gradlew docsSite` passes with the guard on; removing one KDoc block fails it.
