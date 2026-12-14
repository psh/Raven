plugins {
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

// A gallery of the bundled Material icons (compose-raven-material-icons-core): every core icon in
// each style, found by name, at the size chosen, right to left on demand.

kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.executable {
            entryPoint = "raven.sample.icons.main"
            baseName = "icons"
        }
    }
    sourceSets.nativeMain.dependencies {
        implementation(project(":compose-raven-foundation"))
        implementation(project(":compose-raven-material-icons-core"))
    }
    sourceSets.nativeTest.dependencies {
        implementation(project(":compose-raven-test"))
    }
}
