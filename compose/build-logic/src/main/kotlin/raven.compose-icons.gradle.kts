// Bundled icons for a module of this repository: Android vector drawables baked at build time into
// Kotlin getters (`Icons.Filled.Search`), each a baked vector carrying its SVG text, the output a
// source folder of nativeMain. The drawables are the module's own icons/<style>/ or, when
// `ravenIcons { drawables }` names a manifest, a git repository's, downloaded once into
// build/ravenIcons/drawables by the blob ids the manifest lists (git on the PATH).
// updateRavenIconsManifest writes that manifest from an icons artifact's version and a commit; the
// build never runs it.

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

val ravenIcons = extensions.create<RavenIconsExtension>("ravenIcons")
ravenIcons.source.convention(layout.projectDirectory.dir("icons"))
ravenIcons.packageName.convention("raven.compose.material.icons")
ravenIcons.namespace.convention(ravenIcons.packageName.map { "$it.Icons" })
ravenIcons.repository.convention("https://github.com/androidx/androidx")
ravenIcons.folder.convention("compose/material/material/icons/generator/raw-icons")

val downloadRavenIcons = tasks.register<DownloadRavenIcons>("downloadRavenIcons") {
    description = "Fetches the drawables the icons manifest lists, by their git blob ids."
    group = "raven"
    manifest.set(ravenIcons.drawables)
    offline.set(gradle.startParameter.isOffline)
    outputDirectory.set(layout.buildDirectory.dir("ravenIcons/drawables"))
}

// The icons artifact's sources jar, which names the getters the manifest is written for.
val ravenIconsSources = configurations.create("ravenIconsSources") {
    isCanBeConsumed = false
    isTransitive = false
    description = "The sources jar of ravenIcons.artifact, read by updateRavenIconsManifest."
}
ravenIconsSources.dependencies.addLater(ravenIcons.artifact.map { dependencies.create("$it:sources@jar") })

tasks.register<UpdateRavenIconsManifest>("updateRavenIconsManifest") {
    description = "Writes the icons manifest from ravenIcons.artifact's getters and the drawables at ravenIcons.commit."
    group = "raven"
    sourcesJar.from(ravenIconsSources)
    artifact.set(ravenIcons.artifact)
    repository.set(ravenIcons.repository)
    commit.set(ravenIcons.commit)
    folder.set(ravenIcons.folder)
    manifest.set(ravenIcons.drawables)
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
