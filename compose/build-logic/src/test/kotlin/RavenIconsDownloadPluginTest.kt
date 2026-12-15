import com.sun.net.httpserver.HttpServer
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * raven.compose-icons with `ravenIcons { drawables }`, in a build of its own: the stand-in drawables
 * served by a local server laid out as google/material-design-icons, downloaded into the build
 * folder, checked and baked from there.
 */
class RavenIconsDownloadPluginTest {
    private val dir: File = Files.createTempDirectory("raven-compose-icons-download").toFile()
    private val fixtures = File("src/test/resources/icons/drawables")
    private val commit = "0123456789abcdef0123456789abcdef01234567"
    private val download = ":downloadRavenIcons"
    private val generate = ":generateRavenIcons"

    // What the server holds, by upstream path from the repository's root, and how often it was asked.
    private val served = HashMap<String, ByteArray>()
    private val requests = AtomicInteger()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange ->
            requests.incrementAndGet()
            val body = served[exchange.requestURI.path.removePrefix("/upstream/$commit/")]
            if (body == null) exchange.sendResponseHeaders(404, -1) else {
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            exchange.close()
        }
        start()
    }

    @AfterTest
    fun stop() {
        server.stop(0)
        dir.deleteRecursively()
    }

    /** The fixtures, served and listed in a manifest; [sha256] overrides a drawable's hash. */
    private fun project(sha256: (UpstreamDrawable) -> String = { it.sha256 }) {
        File(dir, "settings.gradle.kts").writeText(
            """
            rootProject.name = "icons"
            buildCache { local { directory = file("build-cache") } }
            """.trimIndent(),
        )
        File(dir, "build.gradle.kts").writeText(
            """
            plugins {
                id("raven.native-target")
                id("raven.compose-icons")
            }
            ravenIcons {
                drawables = layout.projectDirectory.file("drawables.txt")
                upstream = "http://127.0.0.1:${server.address.port}/upstream"
            }
            """.trimIndent(),
        )
        val drawables = fixtures.walk().filter { it.isFile }.sortedBy { it.path }.map { file ->
            val drawable = UpstreamDrawable(file.parentFile.name, file.nameWithoutExtension, "action", sha256(file.readBytes()))
            served[drawable.upstreamPath] = file.readBytes()
            drawable
        }.toList()
        File(dir, "drawables.txt").writeText(
            "commit $commit\n" + drawables.joinToString("") { "${it.style}/${it.stem} ${it.category} ${sha256(it)}\n" },
        )
    }

    private fun runner(vararg tasks: String) =
        GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments(*tasks, "--build-cache", "--stacktrace")

    private fun run(vararg tasks: String): BuildResult = runner(*tasks).build()

    @Test
    fun itDownloadsIntoTheBuildFolderAndBakesFromThere() {
        project()
        val result = run(generate)
        assertEquals(TaskOutcome.SUCCESS, result.task(download)?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(generate)?.outcome)
        assertEquals(served.size, requests.get())
        assertEquals(fixtures.resolve("filled/search.xml").readText(), File(dir, "build/ravenIcons/drawables/filled/search.xml").readText())
        val generated = File(dir, "build/generated/ravenIcons/kotlin/raven/compose/material/icons/automirrored/filled/ArrowBack.kt")
        assertTrue("public val Icons.AutoMirrored.Filled.ArrowBack: ImageVector" in generated.readText())
        val again = run(generate)
        assertEquals(TaskOutcome.UP_TO_DATE, again.task(download)?.outcome)
        assertEquals(TaskOutcome.UP_TO_DATE, again.task(generate)?.outcome)
        assertEquals(served.size, requests.get(), "nothing fetched twice")
    }

    @Test
    fun aCleanBuildComesFromTheCacheWithoutTheNetwork() {
        project()
        run(generate)
        File(dir, "build").deleteRecursively()
        server.stop(0)
        val result = run(generate)
        assertEquals(TaskOutcome.FROM_CACHE, result.task(download)?.outcome)
        assertEquals(TaskOutcome.FROM_CACHE, result.task(generate)?.outcome)
    }

    @Test
    fun onlyWhatTheManifestChangedIsFetchedAndWhatItDroppedIsRemoved() {
        project()
        run(generate)
        val manifest = File(dir, "drawables.txt")
        manifest.writeText(manifest.readLines().filterNot { it.startsWith("twotone/star ") }.joinToString("\n"))
        val before = requests.get()
        assertEquals(TaskOutcome.SUCCESS, run(generate).task(download)?.outcome)
        assertEquals(before, requests.get(), "the files kept are not fetched again")
        assertTrue(!File(dir, "build/ravenIcons/drawables/twotone/star.xml").exists())
        assertTrue(!File(dir, "build/generated/ravenIcons/kotlin/raven/compose/material/icons/twotone/Star.kt").exists())
    }

    @Test
    fun aFileThatDoesntMatchItsHashOrIsntThereFailsTheBuildNamingEach() {
        project { if (it.stem == "search") "0".repeat(64) else it.sha256 }
        served.remove(served.keys.single { "/frame/" in it })
        val failed = runner(generate).buildAndFail()
        assertTrue("can't download 2 drawable(s)" in failed.output, failed.output)
        assertTrue("filled/search.xml from http://127.0.0.1:" in failed.output, failed.output)
        assertTrue("expected ${"0".repeat(64)}" in failed.output, failed.output)
        assertTrue("filled/frame.xml from http://127.0.0.1:" in failed.output && "HTTP 404" in failed.output, failed.output)
        assertTrue(!File(dir, "build/ravenIcons/drawables/filled/search.xml").exists(), "a file that doesn't match isn't kept")
    }
}
