import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * raven.compose-icons with `ravenIcons { drawables }`, in a build of its own. The stand-in drawables
 * are committed to a local git repository laid out as androidx's raw-icons, and a local Maven
 * repository holds an icons artifact's sources jar: updateRavenIconsManifest writes the manifest
 * from both, and downloadRavenIcons fetches by its blob ids into the build folder.
 */
class RavenIconsDownloadPluginTest {
    private val dir: File = Files.createTempDirectory("raven-compose-icons-download").toFile()
    private val upstream = File(dir, "upstream")
    private val maven = File(dir, "maven")
    private val build = File(dir, "build-dir")
    private val fixtures = File("src/test/resources/icons/drawables")
    private val folder = "icons/raw-icons"
    private val download = ":downloadRavenIcons"
    private val generate = ":generateRavenIcons"
    private val update = ":updateRavenIconsManifest"
    private lateinit var commit: String

    @AfterTest
    fun removeEverything() {
        dir.deleteRecursively()
    }

    private fun git(vararg args: String): String {
        val process = ProcessBuilder(listOf("git") + args).directory(upstream).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "git ${args.joinToString(" ")}: $output" }
        return output.trim()
    }

    /** The fixtures committed upstream under [folder], with [extra] files beside them, and a build of the plugin. */
    private fun project(extra: Map<String, String> = emptyMap()) {
        upstream.mkdirs()
        git("init", "-q")
        // As GitHub allows: any object may be fetched by its id.
        git("config", "uploadpack.allowAnySHA1InWant", "true")
        fixtures.copyRecursively(File(upstream, folder))
        for ((path, text) in extra) File(upstream, "$folder/$path").apply { parentFile.mkdirs() }.writeText(text)
        File(upstream, "README.md").writeText("Not a drawable.\n")
        git("add", "-A")
        git("-c", "user.name=test", "-c", "user.email=test@example.com", "commit", "-q", "-m", "icons")
        commit = git("rev-parse", "HEAD")
        build.mkdirs()
        File(build, "settings.gradle.kts").writeText(
            """
            rootProject.name = "icons"
            buildCache { local { directory = file("build-cache") } }
            """.trimIndent(),
        )
        File(build, "build.gradle.kts").writeText(
            """
            plugins {
                id("raven.native-target")
                id("raven.compose-icons")
            }
            repositories { maven { url = uri("${maven.toURI()}") } }
            ravenIcons {
                drawables = layout.projectDirectory.file("icons/drawables.txt")
                artifact = "test.icons:icons:1.0"
                repository = "${upstream.invariantSeparatorsPath}"
                commit = "$commit"
                folder = "$folder"
            }
            """.trimIndent(),
        )
    }

    /** The artifact's sources jar, with a getter file for each of [getters] (`filled/Search`, `automirrored/filled/ArrowBack`). */
    private fun artifact(getters: List<String>) {
        val version = File(maven, "test/icons/icons/1.0").apply { mkdirs() }
        File(version, "icons-1.0.pom").writeText(
            """<project><modelVersion>4.0.0</modelVersion><groupId>test.icons</groupId><artifactId>icons</artifactId><version>1.0</version></project>""",
        )
        ZipOutputStream(File(version, "icons-1.0-sources.jar").outputStream()).use { zip ->
            for (getter in getters) {
                zip.putNextEntry(ZipEntry("commonMain/androidx/compose/material/icons/$getter.kt"))
                zip.write("// $getter\n".toByteArray())
                zip.closeEntry()
            }
        }
    }

    // The fixtures' getters, as upstream would have them: ArrowBack mirrored, with its deprecated twin.
    private val fixtureGetters = listOf(
        "filled/Search", "filled/Frame", "filled/_3dBox", "twotone/Star", "filled/ArrowBack", "automirrored/filled/ArrowBack",
    )

    private fun runner(vararg tasks: String) =
        GradleRunner.create().withProjectDir(build).withPluginClasspath().withArguments(*tasks, "--build-cache", "--stacktrace")

    private fun run(vararg tasks: String): BuildResult = runner(*tasks).build()

    private fun fetched(result: BuildResult): String? = Regex("Fetching (\\d+ of \\d+) drawable").find(result.output)?.groupValues?.get(1)

    private val manifest get() = File(build, "icons/drawables.txt")

    @Test
    fun theManifestIsWrittenFromTheArtifactAndTheSource() {
        project(extra = mapOf("filled/unwanted.xml" to File(fixtures, "filled/search.xml").readText()))
        artifact(fixtureGetters)
        val result = run(update)
        assertTrue("Wrote drawables.txt: 5 drawables for 6 getters of test.icons:icons:1.0 (1 file(s) in the folder no getter of it wants)" in result.output, result.output)
        val read = readManifest("drawables.txt", manifest.readText())
        assertEquals(ManifestSource(upstream.invariantSeparatorsPath, commit, folder, "test.icons:icons:1.0"), read.source)
        assertEquals(
            listOf("filled/3d_box.xml", "filled/arrow_back.xml", "filled/frame.xml", "filled/search.xml", "twotone/star.xml"),
            read.drawables.map { it.path },
        )
        assertEquals(gitBlobId(File(fixtures, "filled/search.xml").readBytes()), read.drawables.single { it.stem == "search" }.blob)
        assertTrue("Written by updateRavenIconsManifest" in manifest.readText())
    }

    @Test
    fun aGetterWithNoFileOrAWronglyMirroredOneFailsTheUpdateNamingEach() {
        project()
        artifact(listOf("filled/Search", "filled/Gone", "filled/Frame", "automirrored/filled/Frame", "filled/ArrowBack"))
        val failed = runner(update).buildAndFail()
        assertTrue("filled.Gone: no file in the source folder" in failed.output, failed.output)
        assertTrue(!manifest.exists(), "nothing written")
        artifact(listOf("filled/Search", "filled/Frame", "automirrored/filled/Frame", "filled/ArrowBack"))
        val mirrored = runner(update).buildAndFail()
        assertTrue("filled/frame.xml: autoMirrored is false in the file, but test.icons:icons:1.0 mirrors filled.Frame" in mirrored.output, mirrored.output)
        assertTrue("filled/arrow_back.xml: autoMirrored is true in the file, but test.icons:icons:1.0 doesn't mirror filled.ArrowBack" in mirrored.output, mirrored.output)
    }

    @Test
    fun itFetchesIntoTheBuildFolderAndBakesFromThere() {
        project()
        artifact(fixtureGetters)
        run(update)
        val result = run(generate)
        assertEquals(TaskOutcome.SUCCESS, result.task(download)?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(generate)?.outcome)
        assertEquals("5 of 5", fetched(result))
        assertEquals(fixtures.resolve("filled/search.xml").readText(), File(build, "build/ravenIcons/drawables/filled/search.xml").readText())
        val generated = File(build, "build/generated/ravenIcons/kotlin/raven/compose/material/icons/automirrored/filled/ArrowBack.kt")
        assertTrue("public val Icons.AutoMirrored.Filled.ArrowBack: ImageVector" in generated.readText())
        val again = run(generate)
        assertEquals(TaskOutcome.UP_TO_DATE, again.task(download)?.outcome)
        assertEquals(TaskOutcome.UP_TO_DATE, again.task(generate)?.outcome)
    }

    @Test
    fun aCleanBuildComesFromTheCacheWithoutUpstream() {
        project()
        artifact(fixtureGetters)
        run(update)
        run(generate)
        File(build, "build").deleteRecursively()
        upstream.deleteRecursively()
        val result = run(generate)
        assertEquals(TaskOutcome.FROM_CACHE, result.task(download)?.outcome)
        assertEquals(TaskOutcome.FROM_CACHE, result.task(generate)?.outcome)
    }

    @Test
    fun onlyWhatTheManifestChangedIsFetchedAndWhatItDroppedIsRemoved() {
        project()
        artifact(fixtureGetters)
        run(update)
        run(generate)
        File(build, "build/ravenIcons/drawables/filled/search.xml").appendText("<!-- changed -->")
        manifest.writeText(manifest.readLines().filterNot { it.startsWith("twotone/star ") }.joinToString("\n"))
        val result = run(generate)
        assertEquals(TaskOutcome.SUCCESS, result.task(download)?.outcome)
        assertEquals("1 of 4", fetched(result), "only the file that no longer matches its id")
        assertEquals(fixtures.resolve("filled/search.xml").readText(), File(build, "build/ravenIcons/drawables/filled/search.xml").readText())
        assertTrue(!File(build, "build/ravenIcons/drawables/twotone/star.xml").exists())
        assertTrue(!File(build, "build/generated/ravenIcons/kotlin/raven/compose/material/icons/twotone/Star.kt").exists())
    }

    @Test
    fun aBlobUpstreamDoesntHaveFailsTheBuildNamingIt() {
        project()
        artifact(fixtureGetters)
        run(update)
        val search = readManifest("drawables.txt", manifest.readText()).drawables.single { it.stem == "search" }.blob
        manifest.writeText(manifest.readText().replace(search, "0123456789abcdef0123456789abcdef01234567"))
        val failed = runner(generate).buildAndFail()
        assertTrue("can't download 1 drawable(s)" in failed.output, failed.output)
        assertTrue("filled/search.xml: blob 0123456789abcdef0123456789abcdef01234567 isn't in" in failed.output, failed.output)
    }
}
