---
status: open
---

# API: KDoc for the other modules

Fill the API reference's KDoc for the remaining public modules, as [Docs: the API reference's KDoc and module pages](archive/0539-docs-the-api-references-kdoc-and-module-pages.md) decided, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md).
Exempt: overrides, companion objects, icon getters. Constructor properties: convert the class text
to `@property` tags. Done means 100% of non-exempt declarations and no broken KDoc links (190 across
the build today).

## Deliverables

- [ ] Every non-exempt public declaration of the remaining public modules has KDoc, and its broken KDoc links are fixed.
- [ ] In this order: `compose-raven-test` and `compose-raven-ui-test`, then the optional modules (map 39%, navigation3 36%, xml 46%, vulkan 48%, lottie 54%, circuit 50%, raven-mcp 54%, compose-raven-mcp 86%, and the rest). Built after [API: KDoc for ui](0551-api-kdoc-for-ui.md).
- [ ] `reportUndocumented` and `failOnWarning` turned on for the remaining public modules in the `raven.dokka` convention
      plugin, as each module reaches the bar.

## Checks

- `./gradlew docsSite` passes with the guard on; removing one KDoc block fails it.
