plugins {
    id("raven.native-target")
    id("raven.compose-resources")
    alias(libs.plugins.kotlin.compose)
}

// A port of Raven's examples/studio: NodeGraph, Timeline and ColorPicker; its icon through composeResources/.

kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.executable {
            entryPoint = "raven.sample.studio.main"
            baseName = "studio"
        }
    }
    sourceSets.nativeMain.dependencies { implementation(project(":compose-raven-foundation")) }
    sourceSets.nativeTest {
        dependencies {
            implementation(project(":compose-raven-test"))
            implementation(project(":compose-raven-native"))
        }
    }
}
