import org.gradle.api.GradleException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The manifest downloadRavenIcons fetches and updateRavenIconsManifest writes: read, written,
 * refused; and the artifact's getters matched to a source folder's files.
 */
class RavenIconsManifestTest {
    private val commit = "b58645e43a2826b782b07dbb925ddd1586701366"
    private val blob = "a6b1e2bb10e74a1d1cd0b5b40ec1d6b2a8d73a1e"
    private val source = "source https://github.com/androidx/androidx $commit compose/material/material/icons/generator/raw-icons"

    private fun refused(text: String): String = assertFailsWith<GradleException> { readManifest("drawables.txt", text) }.message!!

    @Test
    fun linesAreReadInOrderPastCommentsAndBlankLines() {
        val manifest = readManifest(
            "drawables.txt",
            """
            # The core set.
            artifact androidx.compose.material:material-icons-core:1.7.8
            $source

            filled/account_box $blob   # a trailing comment
            twotone/arrow_back $blob
            """.trimIndent(),
        )
        assertEquals(
            ManifestSource("https://github.com/androidx/androidx", commit, "compose/material/material/icons/generator/raw-icons", "androidx.compose.material:material-icons-core:1.7.8"),
            manifest.source,
        )
        assertEquals(listOf("filled/account_box.xml", "twotone/arrow_back.xml"), manifest.drawables.map { it.path })
        assertEquals(blob, manifest.drawables.first().blob)
    }

    @Test
    fun aWrittenManifestReadsBack() {
        val source = ManifestSource("/tmp/upstream", commit, "raw-icons", "g:n:1.0")
        val drawables = listOf(ManifestDrawable("twotone", "star", blob), ManifestDrawable("filled", "search", blob))
        val text = writeManifest("Made for a test.\n\nTwo lines.", source, drawables)
        assertTrue(text.startsWith("# Made for a test.\n#\n# Two lines.\n"), text)
        val read = readManifest("drawables.txt", text)
        assertEquals(source, read.source)
        assertEquals(listOf("filled/search.xml", "twotone/star.xml"), read.drawables.map { it.path }, "sorted")
    }

    @Test
    fun everyProblemIsListedWithItsLine() {
        val message = refused(
            """
            $source
            bold/add $blob
            filled/add ABC
            filled/add content $blob
            filled/home $blob
            filled/home $blob
            """.trimIndent(),
        )
        assertTrue("drawables.txt:2: \"bold\" is no style" in message, message)
        assertTrue("drawables.txt:3: \"ABC\" is no git blob id" in message, message)
        assertTrue("drawables.txt:4: \"<style>/<stem> <blob id>\" expected" in message, message)
        assertTrue("drawables.txt:6: filled/home is listed twice" in message, message)
    }

    @Test
    fun theSourceIsRequiredOnceAndInFull() {
        assertTrue("no \"source\" line" in refused("filled/add $blob"))
        assertTrue("commit id, 40 hex digits" in refused("source https://example.com/r 10ecc14 raw-icons\nfilled/add $blob"))
        assertTrue("a second source line" in refused("$source\n$source\nfilled/add $blob"))
        assertTrue("\"artifact <group>:<name>:<version>\" expected" in refused("artifact material-icons\n$source\nfilled/add $blob"))
        assertTrue("no drawables" in refused(source))
    }

    @Test
    fun aBlobIdIsGitsHashOfTheFile() {
        // git hash-object of an empty file, and of "hello\n".
        assertEquals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391", gitBlobId(ByteArray(0)))
        assertEquals("ce013625030ba8dba906f756967f9e9ca394464a", gitBlobId("hello\n".toByteArray()))
    }

    @Test
    fun aNameThatWouldLeaveTheFolderIsRefused() {
        assertTrue("is no drawable name" in refused("$source\nfilled/../x $blob"))
    }

    @Test
    fun theGettersAreReadFromTheSourcesJarsFiles() {
        val icons = artifactIcons(
            sequenceOf(
                "commonMain/androidx/compose/material/icons/Icons.kt",
                "commonMain/androidx/compose/material/icons/filled/Search.kt",
                "commonMain/androidx/compose/material/icons/twotone/_3dRotation.kt",
                "commonMain/androidx/compose/material/icons/automirrored/filled/ArrowBack.kt",
                "commonMain/androidx/compose/material/icons/filled/ArrowBack.kt",
                "META-INF/MANIFEST.MF",
            ),
        )
        assertEquals(setOf("filled.Search", "twotone._3dRotation", "filled.ArrowBack"), icons.drawings)
        assertEquals(setOf("filled.ArrowBack"), icons.autoMirrored)
    }

    @Test
    fun gettersAreMatchedToFilesByTheGeneratorsNames() {
        val icons = ArtifactIcons(setOf("filled.AddChart", "filled.Addchart", "twotone._3dRotation", "filled.Gone"), emptySet())
        val files = mapOf(
            "filled/add_chart.xml" to "1".repeat(40),
            "filled/addchart.xml" to "2".repeat(40),
            "twotone/3d_rotation.xml" to "3".repeat(40),
            "filled/unwanted.xml" to "4".repeat(40),
            "LICENSE.txt" to "5".repeat(40),
        )
        val match = matchIcons(icons, files)
        assertEquals(listOf("filled/add_chart.xml", "filled/addchart.xml", "twotone/3d_rotation.xml"), match.drawables.map { it.path })
        assertEquals(listOf("filled.Gone: no file in the source folder"), match.problems)
        assertEquals(1, match.unused, "unwanted.xml; LICENSE.txt is no drawable")
    }

    @Test
    fun aGetterTwoFilesCouldBeIsAProblem() {
        val match = matchIcons(ArtifactIcons(setOf("filled.Wifi"), emptySet()), mapOf("filled/wifi.xml" to "1".repeat(40), "filled/wifi_.xml" to "2".repeat(40)))
        assertEquals(listOf("filled.Wifi: several files, filled/wifi.xml, filled/wifi_.xml"), match.problems)
    }
}
