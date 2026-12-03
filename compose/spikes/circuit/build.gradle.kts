// Spike (ticket 0313): Circuit's runtime, presenters and retained state under compose-raven's host,
// without circuit-foundation.
// Run: ./gradlew :spikes:circuit:allTests
plugins {
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    sourceSets.nativeTest {
        dependencies {
            implementation(project(":compose-raven-test"))
            implementation(project(":compose-raven-foundation"))
            implementation(project(":compose-raven-native"))
            implementation("com.slack.circuit:circuit-runtime:0.39.0")
            implementation("com.slack.circuit:circuit-runtime-presenter:0.39.0")
            implementation("com.slack.circuit:circuit-retained:0.39.0")
        }
    }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
