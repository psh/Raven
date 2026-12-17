plugins {
    id("raven.dokka")
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

// Voyager over compose-raven: voyager-navigator and voyager-screenmodel run as they are (Navigator,
// CurrentScreen and ScreenModel need only the Compose runtime); this gives them the window's back,
// which Voyager's macOS BackHandler doesn't take. Voyager publishes iOS and macOS only, so the module
// is built on macOS hosts only (settings.gradle.kts).

kotlin {
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-foundation"))
        api(libs.voyager.navigator)
        api(libs.voyager.screenmodel)
        implementation(libs.navigationevent)
        implementation(project(":compose-raven-native"))
    }
    sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
