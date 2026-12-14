import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** raven.compose-icons in a build of its own, over the stand-in drawables: wired, incremental, cacheable. */
class RavenIconsPluginTest {
    private val dir: File = Files.createTempDirectory("raven-compose-icons").toFile()
    private val task = ":generateRavenIcons"

    @AfterTest
    fun removeTheBuild() {
        dir.deleteRecursively()
    }

    private fun project() {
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
            ravenIcons { packageName = "app.icons" }
            // What the plugin adds to nativeMain, for the test to read.
            tasks.register("printSources") {
                val dirs = kotlin.sourceSets.getByName("nativeMain").kotlin.srcDirs
                doLast { dirs.forEach { println("source: " + it.invariantSeparatorsPath) } }
            }
            """.trimIndent(),
        )
        File("src/test/resources/icons/drawables").copyRecursively(File(dir, "icons"))
    }

    private fun run(vararg tasks: String): BuildResult =
        GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments(*tasks, "--build-cache", "--stacktrace").build()

    @Test
    fun itGeneratesIntoNativeMainAndIsThenUpToDate() {
        project()
        assertEquals(TaskOutcome.SUCCESS, run(task).task(task)?.outcome)
        val generated = File(dir, "build/generated/ravenIcons/kotlin/app/icons/automirrored/filled/ArrowBack.kt")
        assertTrue("public val Icons.AutoMirrored.Filled.ArrowBack: ImageVector" in generated.readText())
        assertTrue("import app.icons.Icons" in generated.readText(), "the namespace follows the package")
        assertEquals(TaskOutcome.UP_TO_DATE, run(task).task(task)?.outcome)
        val sources = run("printSources").output
        assertTrue("build/generated/ravenIcons/kotlin" in sources, sources)
    }

    @Test
    fun aChangedDrawableGeneratesAgainAndACleanBuildComesFromTheCache() {
        project()
        run(task)
        File(dir, "icons/filled/search.xml").appendText("<!-- changed -->\n")
        assertEquals(TaskOutcome.SUCCESS, run(task).task(task)?.outcome)
        File(dir, "build").deleteRecursively()
        assertEquals(TaskOutcome.FROM_CACHE, run(task).task(task)?.outcome)
    }

    @Test
    fun aDrawableItCantBakeFailsTheBuild() {
        project()
        File(dir, "icons/filled/bad.xml").writeText(
            """<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" """ +
                """android:viewportWidth="24" android:viewportHeight="24"><group/></vector>""",
        )
        val failed = GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments(task).buildAndFail()
        assertTrue("filled/bad.xml: <group> isn't supported" in failed.output, failed.output)
    }
}
