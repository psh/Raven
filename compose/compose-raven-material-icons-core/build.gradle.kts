plugins {
    id("raven.native-target")
    id("raven.compose-icons")
    alias(libs.plugins.kotlin.compose)
}

// The opt-in bundled Material icons: the core set, 49 names in five styles, baked at build time
// from Google's Android vector drawables vendored in icons/ (see icons/README.md) by the
// raven.compose-icons plugin, and the helpers Material's icons are written with.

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
