plugins {
    id("raven.dokka")
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

// Circuit over compose-raven: Circuit's runtime (screens, navigators, presenters, retained state) as
// it is, and in place of circuit-runtime-ui, circuit-backstack and circuit-foundation, which need
// Compose UI, a Ui taking compose-raven's Modifier, a Circuit of factories, a back stack and its
// Navigator, CircuitContent and NavigableCircuitContent.

kotlin {
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-foundation"))
        api(libs.circuit.runtime)
        api(libs.circuit.runtime.presenter)
        api(libs.circuit.retained)
        implementation(libs.navigationevent)
        implementation(project(":compose-raven-native"))
    }
    sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
