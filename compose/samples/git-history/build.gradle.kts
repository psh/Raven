import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

// libgit2, installed on the machine: Homebrew's on macOS (brew install libgit2), the distribution's
// on Linux (libgit2-dev). -Plibgit2Prefix=<folder holding include/git2.h and lib/> names another.
// The sample's own cinterop over it: compose-raven's library depends on nothing of git.
val libgit2Prefix: String = providers.gradleProperty("libgit2Prefix").orNull
    ?: listOf("/opt/homebrew/opt/libgit2", "/usr/local/opt/libgit2", "/usr").firstOrNull { File(it, "include/git2.h").isFile }
    ?: "/opt/homebrew/opt/libgit2"

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        compilations.getByName("main").cinterops.create("libgit2") {
            definitionFile.set(layout.projectDirectory.file("src/nativeInterop/cinterop/libgit2.def"))
            includeDirs("$libgit2Prefix/include")
            extraOpts("-libraryPath", "$libgit2Prefix/lib")
        }
        binaries.all { linkerOpts("-L$libgit2Prefix/lib", "-lgit2") }
        binaries.executable {
            entryPoint = "raven.sample.githistory.main"
            baseName = "git-history"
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

// Without libgit2's headers, say what to install.
tasks.matching { it.name.startsWith("cinteropLibgit2") }.configureEach {
    doFirst {
        if (!File(libgit2Prefix, "include/git2.h").isFile) {
            throw GradleException(
                "samples/git-history: no git2.h in $libgit2Prefix/include. Install libgit2 (brew install libgit2 " +
                    "on macOS, libgit2-dev on Linux), or pass -Plibgit2Prefix=<the folder holding include/git2.h and lib/>.",
            )
        }
    }
}
