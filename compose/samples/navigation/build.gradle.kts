plugins {
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// A sample of compose-raven's own: the same small app (a list of planets, a page for each) written
// with each navigation library compose-raven supports, one tab each.

kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.executable {
            entryPoint = "raven.sample.navigation.main"
            baseName = "navigation"
        }
    }
    sourceSets.nativeMain.dependencies {
        implementation(project(":compose-raven-foundation"))
        implementation(project(":compose-raven-decompose"))
        implementation(project(":compose-raven-circuit"))
    }
    sourceSets.nativeTest.dependencies {
        implementation(project(":compose-raven-test"))
        implementation(project(":compose-raven-native"))
    }
}
