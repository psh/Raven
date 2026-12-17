plugins {
    id("raven.dokka")
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
    // The tests' NavKeys are @Serializable, as an app's are.
    alias(libs.plugins.kotlin.serialization)
}

// Navigation 3 over compose-raven: navigation3-runtime as on Android, with its Scene layer and
// NavDisplay adapted from AndroidX 1.2.1's navigation3-ui, which needs Compose UI.

kotlin {
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-foundation"))
        api(libs.navigation3.runtime)
        api(libs.lifecycle.viewmodel.navigation3)
        implementation(project(":compose-raven-native"))
    }
    sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
