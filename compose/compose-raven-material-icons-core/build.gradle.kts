plugins {
    id("raven.native-target")
    id("raven.compose-icons")
    alias(libs.plugins.kotlin.compose)
}

// The opt-in bundled Material icons: the core set, 49 names in five styles, baked at build time
// by the raven.compose-icons plugin from Google's Android vector drawables, which it downloads into
// build/ravenIcons/drawables as icons/drawables.txt lists them (see icons/README.md), and the
// helpers Material's icons are written with.

ravenIcons { drawables = layout.projectDirectory.file("icons/drawables.txt") }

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
