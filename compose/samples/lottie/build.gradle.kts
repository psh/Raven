plugins {
    id("raven.native-target")
    id("raven.compose-resources")
    alias(libs.plugins.kotlin.compose)
}

// A sample of compose-raven's own, proving compose-raven-lottie: a hand-made animation from
// composeResources/files/, looping over a Canvas, with a play/pause button and a speed slider.

kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.executable {
            entryPoint = "raven.sample.lottie.main"
            baseName = "lottie"
        }
    }
    sourceSets.nativeMain.dependencies {
        implementation(project(":compose-raven-foundation"))
        implementation(project(":compose-raven-lottie"))
    }
    sourceSets.nativeTest.dependencies {
        implementation(project(":compose-raven-test"))
        implementation(project(":compose-raven-native"))
    }
}
