// The API reference for one public module: Dokka over its public API, without compose-raven's
// internal layer, with links out to AndroidX and kotlinx and back to the source on GitHub.
// Applied by each public module; raven.docs-site at the root collects them into one reference.

import org.jetbrains.dokka.gradle.DokkaExtension
import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier

plugins {
    id("org.jetbrains.dokka")
}

extensions.configure<DokkaExtension> {
    dokkaSourceSets.configureEach {
        documentedVisibilities(VisibilityModifier.Public)
        // The binding layer apps never call (raven.compose.ui.InternalComposeRavenApi).
        suppressAnnotatedWith.add("raven.compose.ui.InternalComposeRavenApi")
        // raven-mcp's @CName exports are for C, not for Kotlin apps.
        suppressedFiles.from(project.file("src/nativeMain/kotlin/raven/mcp/Exports.kt"))
        // The icon modules' getters are generated at build time; document them all the same.
        suppressGeneratedFiles.set(false)
        // The module's overview page, headed "# Module <name>", when the module has one.
        project.file("Module.md").takeIf { it.exists() }?.let { includes.from(it) }

        sourceLink {
            localDirectory.set(rootDir.resolve(".."))
            remoteUrl("https://github.com/psh/Raven/blob/compose-raven")
            remoteLineSuffix.set("#L")
        }
        externalDocumentationLinks.register("androidx") {
            url("https://developer.android.com/reference/kotlin/")
            packageListUrl("https://developer.android.com/reference/kotlin/androidx/package-list")
        }
        externalDocumentationLinks.register("kotlinx-coroutines") {
            url("https://kotlinlang.org/api/kotlinx.coroutines/")
        }
        externalDocumentationLinks.register("kotlinx-serialization") {
            url("https://kotlinlang.org/api/kotlinx.serialization/")
        }
        externalDocumentationLinks.register("kotlinx-datetime") {
            url("https://kotlinlang.org/api/kotlinx-datetime/")
        }
    }
}
