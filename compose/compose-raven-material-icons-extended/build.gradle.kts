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

ravenIcons { drawables = layout.projectDirectory.file("icons/drawables.txt") }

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
