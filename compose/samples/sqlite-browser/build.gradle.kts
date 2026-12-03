plugins {
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

// A sample of compose-raven's own, not a port: a browser of SQLite databases (the schema, a table's
// rows, typed SQL, a diagram of the foreign keys), proving the lists at scale against real data.
// SQLite comes through Touchlab's SQLiter, which links the system's libsqlite3.

kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.executable {
            entryPoint = "raven.sample.sqlitebrowser.main"
            baseName = "sqlite-browser"
        }
        // SQLiter calls the system's SQLite, which every binary links (the tests' too).
        binaries.all { linkerOpts("-lsqlite3") }
    }
    sourceSets.nativeMain.dependencies {
        implementation(project(":compose-raven-foundation"))
        implementation(libs.sqliter)
    }
    sourceSets.nativeTest.dependencies {
        implementation(project(":compose-raven-test"))
        implementation(project(":compose-raven-native"))
    }
}
