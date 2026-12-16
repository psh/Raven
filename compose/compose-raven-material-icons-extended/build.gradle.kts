plugins {
    id("raven.native-target")
    id("raven.compose-icons")
    // For the tests' setContent; the getters themselves need no compose compiler.
    alias(libs.plugins.kotlin.compose)
}

// The opt-in extended Material icons: the 2,080 names beyond the core set, in five styles, baked at
// build time by the raven.compose-icons plugin from Google's Android vector drawables, which it
// fetches into build/ravenIcons/drawables as icons/drawables.txt lists them (see icons/README.md).
// The Icons objects they extend are compose-raven-material-icons-core's, as with upstream's
// material-icons-extended.

// The pin: Compose's material-icons-extended at this version, its drawables from androidx's raw-icons at this
// commit (unchanged from February 2023 until androidx removed it in May 2024). To change it, edit
// these and run updateRavenIconsManifest (see icons/README.md).
ravenIcons {
    drawables = layout.projectDirectory.file("icons/drawables.txt")
    artifact = "androidx.compose.material:material-icons-extended:1.7.8"
    commit = "b58645e43a2826b782b07dbb925ddd1586701366"
}

kotlin {
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-material-icons-core"))
    }
    sourceSets.nativeTest.dependencies {
        implementation(project(":compose-raven-foundation"))
        implementation(project(":compose-raven-test"))
    }
    sourceSets.matching { it.name.endsWith("Test") }.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
