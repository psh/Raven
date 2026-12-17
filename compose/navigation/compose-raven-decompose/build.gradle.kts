plugins {
    id("raven.dokka")
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
    // The tests' configurations are @Serializable, as an app's are.
    alias(libs.plugins.kotlin.serialization)
}

// Decompose over compose-raven: Decompose's core (components, childStack, Essenty's lifecycle, state
// keeping and back handling) as it is, and in place of its extensions-compose, which needs Compose
// UI, subscribeAsState, Children and a root ComponentContext tied to the window. Decompose publishes
// no mingwX64.

kotlin {
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-foundation"))
        api(libs.decompose)
        implementation(libs.navigationevent)
        implementation(project(":compose-raven-native"))
    }
    sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
