// Bundled icons for a module of this repository: Android vector drawables baked at build time into
// Kotlin getters (`Icons.Filled.Search`), each a baked vector carrying its SVG text, the output a
// source folder of nativeMain. The drawables are the module's own icons/<style>/ or, when
// `ravenIcons { drawables }` names a manifest, Google's, downloaded once into
// build/ravenIcons/drawables and checked against the manifest's SHA-256s.

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

val ravenIcons = extensions.create<RavenIconsExtension>("ravenIcons")
ravenIcons.source.convention(layout.projectDirectory.dir("icons"))
ravenIcons.packageName.convention("raven.compose.material.icons")
ravenIcons.namespace.convention(ravenIcons.packageName.map { "$it.Icons" })
ravenIcons.upstream.convention("https://raw.githubusercontent.com/google/material-design-icons")

val downloadRavenIcons = tasks.register<DownloadRavenIcons>("downloadRavenIcons") {
    description = "Downloads the drawables the icons manifest lists and checks their SHA-256s."
    group = "raven"
    manifest.set(ravenIcons.drawables)
    upstream.set(ravenIcons.upstream)
    offline.set(gradle.startParameter.isOffline)
    outputDirectory.set(layout.buildDirectory.dir("ravenIcons/drawables"))
}

val generateRavenIcons = tasks.register<GenerateRavenIcons>("generateRavenIcons") {
    description = "Bakes the icon drawables into Kotlin getters."
    group = "raven"
    // flatMap keeps the download as a dependency of the generator when a manifest is set.
    source.set(ravenIcons.drawables.flatMap { downloadRavenIcons.flatMap { it.outputDirectory } }.orElse(ravenIcons.source))
    packageName.set(ravenIcons.packageName)
    namespace.set(ravenIcons.namespace)
    outputDirectory.set(layout.buildDirectory.dir("generated/ravenIcons/kotlin"))
}

plugins.withId("org.jetbrains.kotlin.multiplatform") {
    val multiplatform = extensions.getByType<KotlinMultiplatformExtension>()
    multiplatform.sourceSets.matching { it.name == "nativeMain" }.configureEach { kotlin.srcDir(generateRavenIcons) }
}
