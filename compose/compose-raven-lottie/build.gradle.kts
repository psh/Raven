import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.HostManager
import org.jetbrains.kotlin.konan.target.KonanTarget
import java.net.URI
import java.security.MessageDigest

plugins {
    id("raven.dokka")
    id("raven.native-target")
    alias(libs.plugins.kotlin.compose)
}

// The opt-in Lottie module: Lottie animations drawn by ThorVG's CPU engine into an ImageBitmap.
//
// ThorVG is built from source at a pinned version, beside libraven: the tarball of its tag is
// downloaded once, checked against its SHA-256, extracted under compose/build/thorvg, and compiled
// by thorvg/CMakeLists.txt (CMake, as libraven: ThorVG's own build is Meson) into
// compose/build/thorvg/<target>/libthorvg.a, which the cinterop embeds. Nothing is installed.

val thorvgVersion = "1.1.4"
val thorvgSha256 = "efd8162187992d2ab33851a6da1668f05e2b5e725b307b344d2c1bdff44d7b0d"
val thorvgUrl = "https://github.com/thorvg/thorvg/archive/refs/tags/v$thorvgVersion.tar.gz"

val hostTarget = HostManager.host
val thorvgDir = rootProject.layout.buildDirectory.dir("thorvg")
val thorvgArchive = thorvgDir.map { it.file("thorvg-$thorvgVersion.tar.gz") }
val thorvgSource = thorvgDir.map { it.dir("thorvg-$thorvgVersion") }
val thorvgBuildDir = thorvgDir.map { it.dir(hostTarget.name) }

val downloadThorvg = tasks.register("downloadThorvg") {
    description = "Downloads ThorVG $thorvgVersion's source and checks its SHA-256."
    val archive = thorvgArchive
    outputs.file(archive)
    doLast {
        val file = archive.get().asFile
        fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        if (file.exists() && sha256(file.readBytes()) == thorvgSha256) return@doLast
        file.parentFile.mkdirs()
        val bytes = URI(thorvgUrl).toURL().openStream().use { it.readBytes() }
        val actual = sha256(bytes)
        if (actual != thorvgSha256) {
            throw GradleException("ThorVG $thorvgVersion from $thorvgUrl: SHA-256 $actual, expected $thorvgSha256")
        }
        file.writeBytes(bytes)
    }
}

val extractThorvg = tasks.register<Exec>("extractThorvg") {
    description = "Extracts ThorVG's source under compose/build/thorvg."
    dependsOn(downloadThorvg)
    inputs.file(thorvgArchive)
    outputs.dir(thorvgSource)
    commandLine("tar", "xzf", thorvgArchive.get().asFile.absolutePath, "-C", thorvgDir.get().asFile.absolutePath)
}

val configureThorvg = tasks.register<Exec>("configureThorvg") {
    description = "Configures ThorVG with CMake: the CPU engine and the Lottie loader only."
    dependsOn(extractThorvg)
    inputs.file(layout.projectDirectory.file("thorvg/CMakeLists.txt"))
    inputs.dir(thorvgSource)
    outputs.file(thorvgBuildDir.map { it.file("CMakeCache.txt") })
    val args = mutableListOf(
        "cmake", "-S", layout.projectDirectory.dir("thorvg").asFile.absolutePath,
        "-B", thorvgBuildDir.get().asFile.absolutePath,
        "-DCMAKE_BUILD_TYPE=Release",
        "-DTHORVG_SOURCE_DIR=${thorvgSource.get().asFile.absolutePath}",
        "-DTHORVG_VERSION=$thorvgVersion",
    )
    if (hostTarget == KonanTarget.MACOS_ARM64) {
        // As libraven: Kotlin/Native's minimum macOS version.
        args += listOf("-DCMAKE_OSX_ARCHITECTURES=arm64", "-DCMAKE_OSX_DEPLOYMENT_TARGET=11.0")
    }
    commandLine(args)
}

val buildThorvg = tasks.register<Exec>("buildThorvg") {
    description = "Builds libthorvg.a for this host."
    dependsOn(configureThorvg)
    inputs.file(thorvgBuildDir.map { it.file("CMakeCache.txt") })
    outputs.file(thorvgBuildDir.map { it.file("libthorvg.a") })
    commandLine("cmake", "--build", thorvgBuildDir.get().asFile.absolutePath, "--target", "thorvg", "--parallel")
}

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        compilations.getByName("main").cinterops.create("thorvg") {
            definitionFile.set(layout.projectDirectory.file("src/nativeInterop/cinterop/thorvg.def"))
            includeDirs(thorvgSource.get().dir("src/bindings/capi").asFile)
            extraOpts("-libraryPath", thorvgBuildDir.get().asFile.absolutePath)
            tasks.named(interopProcessingTaskName) {
                dependsOn(buildThorvg)
                // The klib embeds libthorvg.a, so a rebuilt library must re-run it.
                inputs.files(buildThorvg)
            }
        }
    }
    sourceSets.nativeMain.dependencies {
        api(project(":compose-raven-foundation"))
        implementation(project(":compose-raven-native"))
    }
    sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }
    sourceSets.all { languageSettings.optIn("raven.compose.ui.InternalComposeRavenApi") }
}
