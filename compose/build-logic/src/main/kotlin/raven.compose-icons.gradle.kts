// Bundled icons for a module of this repository: the Android vector drawables of icons/<style>/,
// baked at build time into Kotlin getters (`Icons.Filled.Search`), each a baked vector carrying its
// SVG text, the output a source folder of nativeMain. Offline: the drawables are checked in.

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

val ravenIcons = extensions.create<RavenIconsExtension>("ravenIcons")
ravenIcons.source.convention(layout.projectDirectory.dir("icons"))
ravenIcons.packageName.convention("raven.compose.material.icons")
ravenIcons.namespace.convention(ravenIcons.packageName.map { "$it.Icons" })

val generateRavenIcons = tasks.register<GenerateRavenIcons>("generateRavenIcons") {
    description = "Bakes the icon drawables into Kotlin getters."
    group = "raven"
    source.set(ravenIcons.source)
    packageName.set(ravenIcons.packageName)
    namespace.set(ravenIcons.namespace)
    outputDirectory.set(layout.buildDirectory.dir("generated/ravenIcons/kotlin"))
}

plugins.withId("org.jetbrains.kotlin.multiplatform") {
    val multiplatform = extensions.getByType<KotlinMultiplatformExtension>()
    multiplatform.sourceSets.matching { it.name == "nativeMain" }.configureEach { kotlin.srcDir(generateRavenIcons) }
}
