import org.gradle.api.GradleException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The manifest of Google's drawables that downloadRavenIcons fetches: read, mapped to upstream, refused. */
class RavenIconsManifestTest {
    private val commit = "10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7"
    private val hash = "a6b1e2bb10e74a1d1cd0b5b40ec1d6b2a8d73a1e"

    private fun refused(text: String): String = assertFailsWith<GradleException> { readManifest("drawables.txt", text) }.message!!

    @Test
    fun linesAreReadInOrderPastCommentsAndBlankLines() {
        val manifest = readManifest(
            "drawables.txt",
            """
            # The core set.
            commit $commit

            filled/account_box action $hash   # a trailing comment
            twotone/arrow_back navigation $hash
            """.trimIndent(),
        )
        assertEquals(commit, manifest.commit)
        assertEquals(listOf("filled/account_box.xml", "twotone/arrow_back.xml"), manifest.drawables.map { it.path })
        assertEquals(hash, manifest.drawables.first().blob)
    }

    @Test
    fun eachStyleMapsToItsUpstreamFolderAndPrefix() {
        fun upstream(style: String) = UpstreamDrawable(style, "arrow_back", "navigation", hash).upstreamPath
        assertEquals("android/navigation/arrow_back/materialicons/black/res/drawable/baseline_arrow_back_24.xml", upstream("filled"))
        assertEquals("android/navigation/arrow_back/materialiconsoutlined/black/res/drawable/outline_arrow_back_24.xml", upstream("outlined"))
        assertEquals("android/navigation/arrow_back/materialiconsround/black/res/drawable/round_arrow_back_24.xml", upstream("rounded"))
        assertEquals("android/navigation/arrow_back/materialiconssharp/black/res/drawable/sharp_arrow_back_24.xml", upstream("sharp"))
        assertEquals("android/navigation/arrow_back/materialiconstwotone/black/res/drawable/twotone_arrow_back_24.xml", upstream("twotone"))
    }

    @Test
    fun everyProblemIsListedWithItsLine() {
        val message = refused(
            """
            commit $commit
            bold/add content $hash
            filled/add content ABC
            filled/add content
            filled/home action $hash
            filled/home action $hash
            """.trimIndent(),
        )
        assertTrue("drawables.txt:2: \"bold\" is no style" in message, message)
        assertTrue("drawables.txt:3: \"ABC\" is no git blob id" in message, message)
        assertTrue("drawables.txt:4: \"<style>/<stem> <category> <blob id>\" expected" in message, message)
        assertTrue("drawables.txt:6: filled/home is listed twice" in message, message)
    }

    @Test
    fun theCommitIsRequiredOnceAndInFull() {
        assertTrue("no \"commit\" line" in refused("filled/add content $hash"))
        assertTrue("40 hex digits" in refused("commit 10ecc14\nfilled/add content $hash"))
        assertTrue("a second commit line" in refused("commit $commit\ncommit $commit\nfilled/add content $hash"))
        assertTrue("no drawables" in refused("commit $commit"))
    }

    @Test
    fun aBlobIdIsGitsHashOfTheFile() {
        // git hash-object of an empty file, and of "hello\n".
        assertEquals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391", gitBlobId(ByteArray(0)))
        assertEquals("ce013625030ba8dba906f756967f9e9ca394464a", gitBlobId("hello\n".toByteArray()))
    }

    @Test
    fun aNameThatWouldLeaveTheFolderIsRefused() {
        assertTrue("is no drawable name" in refused("commit $commit\nfilled/../x content $hash"))
    }
}
