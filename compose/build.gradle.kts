plugins {
    // The documentation site: the Dokka reference and docsSite (build-logic).
    id("raven.docs-site")
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
