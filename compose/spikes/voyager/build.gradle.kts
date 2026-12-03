// Spike (ticket 0313): Voyager's navigator and screen models under compose-raven's host.
// Run: ./gradlew :spikes:voyager:allTests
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
            implementation("cafe.adriel.voyager:voyager-navigator:2.2.21-1.10.3")
            implementation("cafe.adriel.voyager:voyager-screenmodel:2.2.21-1.10.3")
        }
    }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
