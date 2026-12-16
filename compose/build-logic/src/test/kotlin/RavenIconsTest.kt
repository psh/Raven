import org.gradle.api.GradleException
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The icon generator: Android vector drawables read, baked into SVG text and written as getters
 * (Icons: the raven.compose-icons generator). The fixtures are stand-ins drawn for these tests.
 */
class RavenIconsTest {
    private val fixtures = File("src/test/resources/icons/drawables")
    private val golden = File("src/test/resources/icons/golden")
    private val scratch: File = Files.createTempDirectory("raven-icons").toFile()

    @AfterTest
    fun removeTheScratch() {
        scratch.deleteRecursively()
    }

    private fun drawable(paths: String, vector: String = ""): String =
        """
        <vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"
            android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24" $vector>
        $paths
        </vector>
        """.trimIndent()

    private fun read(paths: String, vector: String = "") = readDrawable("filled/test.xml", drawable(paths, vector))

    private fun refused(paths: String, vector: String = ""): String =
        assertFailsWith<IconException> { read(paths, vector) }.message!!

    @Test
    fun aPlainIconIsOnePathInCurrentColour() {
        val drawing = readDrawable("filled/search.xml", File(fixtures, "filled/search.xml").readText())
        assertEquals(false, drawing.autoMirrored)
        assertEquals(
            "<svg width=\"24\" height=\"24\" viewBox=\"0 0 24 24\"><path d=\"M10,3a7,7 0,1 0,4.2 12.6l5.1,5.1 1.4,-1.4 -5.1,-5.1A7,7 " +
                "0,0 0,10 3zM10,5a5,5 0,1 1,0 10a5,5 0,1 1,0 -10z\" fill=\"currentColor\"/></svg>",
            bakedSvg(drawing),
            "the path data as written, the white fill and the tint gone",
        )
    }

    @Test
    fun alphasAndTheEvenOddRuleAreKeptInPathOrder() {
        val twoTone = readDrawable("twotone/star.xml", File(fixtures, "twotone/star.xml").readText())
        assertEquals(listOf("0.3", null), twoTone.paths.map { it.alpha }, "the light layer first")
        assertEquals(listOf("0.87"), read("""<path android:fillAlpha="0.87" android:pathData="M0,0h1v1z"/>""").paths.map { it.alpha })
        assertEquals(listOf(null), read("""<path android:fillAlpha="1.0" android:pathData="M0,0h1v1z"/>""").paths.map { it.alpha }, "whole is no alpha")
        val frame = readDrawable("filled/frame.xml", File(fixtures, "filled/frame.xml").readText())
        assertTrue("fill-rule=\"evenodd\"" in bakedSvg(frame), bakedSvg(frame))
        assertEquals(false, read("""<path android:fillType="nonZero" android:pathData="M0,0h1v1z"/>""").paths.single().evenOdd)
    }

    @Test
    fun aStrokeAlphaWithNoStrokeIsIgnoredAsTwoToneLayersCarryIt() {
        val path = read("""<path android:fillAlpha="0.3" android:strokeAlpha="0.3" android:pathData="M0,0h1v1z"/>""").paths.single()
        assertEquals(IconPath("M0,0h1v1z", "0.3", false), path)
    }

    @Test
    fun autoMirroredIsRead() {
        assertEquals(true, readDrawable("filled/arrow_back.xml", File(fixtures, "filled/arrow_back.xml").readText()).autoMirrored)
    }

    @Test
    fun whitespaceInPathDataCollapses() {
        assertEquals("M0,0 h1 v1 z", read("<path android:pathData=\"  M0,0\n        h1\tv1   z \"/>").paths.single().pathData)
    }

    @Test
    fun anythingABakedIconCantHoldIsRefusedNamingTheFile() {
        assertTrue("filled/test.xml" in refused("""<group><path android:pathData="M0,0h1v1z"/></group>"""))
        assertTrue("<group>" in refused("""<group><path android:pathData="M0,0h1v1z"/></group>"""))
        assertTrue("<clip-path>" in refused("""<clip-path android:pathData="M0,0h1v1z"/><path android:pathData="M0,0h1v1z"/>"""))
        assertTrue("strokes" in refused("""<path android:strokeColor="#FF000000" android:strokeWidth="1" android:pathData="M0,0h1v1z"/>"""))
        assertTrue(
            "gradient" in refused(
                """<path android:pathData="M0,0h1v1z"><aapt:attr name="android:fillColor"><gradient android:type="linear"/></aapt:attr></path>""",
            ),
        )
        assertTrue("a second colour" in refused("""<path android:fillColor="#FF2196F3" android:pathData="M0,0h1v1z"/>"""))
        assertTrue("android:alpha" in refused("""<path android:pathData="M0,0h1v1z"/>""", vector = "android:alpha=\"0.5\""))
        assertTrue("android:trimPathEnd" in refused("""<path android:trimPathEnd="0.5" android:pathData="M0,0h1v1z"/>"""))
        assertTrue("no android:pathData" in refused("""<path android:fillColor="@android:color/white"/>"""))
        assertTrue("no <path>" in refused(""))
        assertTrue("outside 0 to 1" in refused("""<path android:fillAlpha="1.5" android:pathData="M0,0h1v1z"/>"""))
        assertTrue("fillType" in refused("""<path android:fillType="winding" android:pathData="M0,0h1v1z"/>"""))
        assertTrue("not XML" in assertFailsWith<IconException> { readDrawable("filled/bad.xml", "<vector") }.message!!)
        assertTrue("a <vector> drawable" in assertFailsWith<IconException> { readDrawable("filled/bad.xml", "<shape/>") }.message!!)
    }

    @Test
    fun theBuildFailsListingEveryDrawableItCantBake() {
        File(scratch, "filled").mkdirs()
        File(scratch, "filled/one.xml").writeText(drawable("""<group/>"""))
        File(scratch, "filled/two.xml").writeText(drawable("""<path android:fillColor="#FF000000" android:pathData="M0,0h1v1z"/>"""))
        File(scratch, "filled/fine.xml").writeText(drawable("""<path android:pathData="M0,0h1v1z"/>"""))
        val failure = assertFailsWith<GradleException> { iconSources(scratch, "app.icons", "app.icons.Icons") }.message!!
        assertTrue("2 drawable(s)" in failure && "filled/one.xml" in failure && "filled/two.xml" in failure, failure)
    }

    @Test
    fun namesFollowComposesIcons() {
        assertEquals("ArrowBack", iconName("arrow_back"))
        assertEquals("_3dRotation", iconName("3d_rotation"))
        assertEquals("Search", iconName("search"))
        assertEquals("TwoTone", styleName("twotone"))
        assertEquals("Filled", styleName("filled"))
    }

    @Test
    fun anAutoMirroredIconIsTwoGettersTheOtherIconsOne() {
        val paths = iconSources(fixtures, "raven.compose.material.icons", "raven.compose.material.icons.Icons").map { it.first }
        assertEquals(
            listOf(
                "raven/compose/material/icons/filled/_3dBox.kt",
                "raven/compose/material/icons/automirrored/filled/ArrowBack.kt",
                "raven/compose/material/icons/filled/ArrowBack.kt",
                "raven/compose/material/icons/filled/Frame.kt",
                "raven/compose/material/icons/filled/Search.kt",
                "raven/compose/material/icons/twotone/Star.kt",
            ),
            paths,
        )
    }

    /** Every getter the fixtures make, byte for byte. RAVEN_UPDATE_GOLDEN=1 writes them afresh, to review. */
    @Test
    fun theGeneratedFilesMatchTheGoldenOnes() {
        val sources = iconSources(fixtures, "raven.compose.material.icons", "raven.compose.material.icons.Icons")
        for ((path, text) in sources) {
            val expected = File(golden, path)
            if (System.getenv("RAVEN_UPDATE_GOLDEN") == "1") expected.apply { parentFile.mkdirs() }.writeText(text)
            assertEquals(expected.readText(), text, path)
        }
        assertEquals(sources.size, golden.walkTopDown().count { it.isFile }, "no golden file left over")
    }

    @Test
    fun namesDifferingOnlyInCaseGetFilesOfTheirOwn() {
        // Upstream has both add_chart (AddChart) and addchart (Addchart).
        val search = File(fixtures, "filled/search.xml").readText()
        File(scratch, "filled").mkdirs()
        File(scratch, "filled/add_chart.xml").writeText(search)
        File(scratch, "filled/addchart.xml").writeText(search)
        val sources = iconSources(scratch, "app.icons", "app.icons.Icons")
        assertEquals(listOf("app/icons/filled/AddChart.kt", "app/icons/filled/Addchart_addchart.kt"), sources.map { it.first })
        assertTrue("public val Icons.Filled.Addchart: ImageVector" in sources[1].second)
    }
}
