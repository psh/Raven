plugins {
    id("raven.dokka")
    id("raven.native-target")
    id("raven.compose-icons")
    alias(libs.plugins.kotlin.compose)
}

// The opt-in bundled Material icons: the core set, 49 names in five styles, baked at build time
// by the raven.compose-icons plugin from Google's Android vector drawables, which it downloads into
// build/ravenIcons/drawables as icons/drawables.txt lists them (see icons/README.md), and the
// helpers Material's icons are written with.

// The pin: Compose's material-icons-core at this version, its drawables from androidx's raw-icons at this
// commit (unchanged from February 2023 until androidx removed it in May 2024). To change it, edit
// these and run updateRavenIconsManifest (see icons/README.md).
ravenIcons {
    drawables = layout.projectDirectory.file("icons/drawables.txt")
    artifact = "androidx.compose.material:material-icons-core:1.7.8"
    commit = "b58645e43a2826b782b07dbb925ddd1586701366"
}

kotlin {
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-ui"))
    }
    sourceSets.nativeTest.dependencies {
        implementation(project(":compose-raven-foundation"))
        implementation(project(":compose-raven-test"))
    }
    sourceSets.matching { it.name.endsWith("Test") }.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
