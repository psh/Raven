import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * raven.compose-icons with `ravenIcons { drawables }`, in a build of its own: the stand-in drawables
 * committed to a local git repository laid out as google/material-design-icons, fetched by their
 * blob ids into the build folder and baked from there.
 */
class RavenIconsDownloadPluginTest {
    private val dir: File = Files.createTempDirectory("raven-compose-icons-download").toFile()
    private val upstream = File(dir, "upstream")
    private val build = File(dir, "build-dir")
    private val fixtures = File("src/test/resources/icons/drawables")
    private val download = ":downloadRavenIcons"
    private val generate = ":generateRavenIcons"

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

    /** The fixtures, committed upstream and listed in a manifest; [blob] overrides a drawable's id. */
    private fun project(blob: (UpstreamDrawable) -> String = { it.blob }) {
        upstream.mkdirs()
        git("init", "-q")
        // As GitHub allows: any object may be fetched by its id.
        git("config", "uploadpack.allowAnySHA1InWant", "true")
        val drawables = fixtures.walk().filter { it.isFile }.sortedBy { it.path }.map { file ->
            val drawable = UpstreamDrawable(file.parentFile.name, file.nameWithoutExtension, "action", gitBlobId(file.readBytes()))
            file.copyTo(File(upstream, drawable.upstreamPath))
            drawable
        }.toList()
        git("add", "-A")
        git("-c", "user.name=test", "-c", "user.email=test@example.com", "commit", "-q", "-m", "icons")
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
            ravenIcons {
                drawables = layout.projectDirectory.file("drawables.txt")
                upstream = "${upstream.invariantSeparatorsPath}"
            }
            """.trimIndent(),
        )
        File(build, "drawables.txt").writeText(
            "commit ${git("rev-parse", "HEAD")}\n" + drawables.joinToString("") { "${it.style}/${it.stem} ${it.category} ${blob(it)}\n" },
        )
    }

    private fun runner(vararg tasks: String) =
        GradleRunner.create().withProjectDir(build).withPluginClasspath().withArguments(*tasks, "--build-cache", "--stacktrace")

    private fun run(vararg tasks: String): BuildResult = runner(*tasks).build()

    private fun fetched(result: BuildResult): String? = Regex("Fetching (\\d+ of \\d+) drawable").find(result.output)?.groupValues?.get(1)

    @Test
    fun itFetchesIntoTheBuildFolderAndBakesFromThere() {
        project()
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
        run(generate)
        File(build, "build/ravenIcons/drawables/filled/search.xml").appendText("<!-- changed -->")
        val manifest = File(build, "drawables.txt")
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
        project { if (it.stem == "search") "0123456789abcdef0123456789abcdef01234567" else it.blob }
        val failed = runner(generate).buildAndFail()
        assertTrue("can't download 1 drawable(s)" in failed.output, failed.output)
        assertTrue("filled/search.xml: blob 0123456789abcdef0123456789abcdef01234567 isn't in" in failed.output, failed.output)
    }
}
