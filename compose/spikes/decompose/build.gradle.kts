// Spike (ticket 0313): Decompose's core under compose-raven's host, without extensions-compose.
// Run: ./gradlew :spikes:decompose:allTests
plugins {
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.nativeTest {
        dependencies {
            implementation(project(":compose-raven-test"))
            implementation(project(":compose-raven-foundation"))
            implementation(project(":compose-raven-native"))
            implementation("com.arkivanov.decompose:decompose:3.6.2")
        }
    }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
