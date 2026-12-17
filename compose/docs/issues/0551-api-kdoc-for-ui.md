---
status: open
---

# API: KDoc for ui

Fill the API reference's KDoc for `compose-raven-ui`, as [Docs: the API reference's KDoc and module pages](archive/0539-docs-the-api-references-kdoc-and-module-pages.md) decided, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md).
Exempt: overrides, companion objects, icon getters. Constructor properties: convert the class text
to `@property` tags. Done means 100% of non-exempt declarations and no broken KDoc links (190 across
the build today).

## Deliverables

- [ ] Every non-exempt public declaration of `compose-raven-ui` has KDoc, and its broken KDoc links are fixed.
- [ ] 758 gaps at the Dokka research's count (62% documented), most of them constructor properties.
- [ ] `reportUndocumented` and `failOnWarning` turned on for `compose-raven-ui` in the `raven.dokka` convention
      plugin, as each module reaches the bar.

## Checks

- `./gradlew docsSite` passes with the guard on; removing one KDoc block fails it.
