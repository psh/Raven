@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.themes

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rmdir
import platform.posix.usleep
import raven.cinterop.RColorRole
import raven.cinterop.R_COLOR_ACCENT
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.R_LOOK_RAVEN_DARK
import raven.cinterop.R_LOOK_WINDOWS_LIGHT
import raven.cinterop.Rid
import raven.cinterop.Rlook_get
import raven.cinterop.Rtheme_get_color
import raven.cinterop.Rtheme_get_name
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_color
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_theme
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.ravenColor
import raven.compose.ui.platform.UriHandler
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.theme.Look
import raven.compose.ui.theme.RavenTheme
import raven.native.toRavenString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemesTest {
    private val directory = memScoped {
        checkNotNull(mkdtemp("/tmp/compose-raven-themes-XXXXXX".cstr.getPointer(this))) { "no temporary directory" }.toKString()
    }
    private val savePath = "$directory/my-theme.xml"
    private val notesPath = "$directory/notes.md"

    @AfterTest
    fun removeFiles() {
        remove(savePath)
        remove(notesPath)
        rmdir(directory)
    }

    private fun RavenTestScope.startThemes(notes: String = "$EXAMPLE_DIR/notes.md") {
        setApplicationContent { ThemesApp(EXAMPLE_DIR, onCloseRequest = {}, notesPath = notes, savePath = savePath) }
        waitForIdle()
    }

    private fun color(widget: Rid, role: RColorRole): Color = ravenColor { r, g, b, a -> Rwidget_get_color(widget, role, r, g, b, a) }

    private fun themeColor(role: RColorRole): Color = ravenColor { r, g, b, a -> Rtheme_get_color(role, r, g, b, a) }

    private fun themeName(): String = Rtheme_get_name().toRavenString()

    /**
     * What `RavenTheme.colors` gives the sample's widgets, the muted status line, and what the theme
     * gives the class "danger": [danger] as the accent of the Delete button and the Danger switch,
     * null for a theme with no such style, where they keep the theme's accent.
     */
    private fun RavenTestScope.assertColorsFollowTheAppTheme(danger: Color? = null) {
        val text = themeColor(R_COLOR_TEXT)
        assertEquals(Color(text.red, text.green, text.blue, 0.65f), color(onNodeWithTag("status").fetchWidget(), R_COLOR_TEXT))
        val accent = danger ?: themeColor(R_COLOR_ACCENT)
        assertEquals(accent, color(onNodeWithTag("delete").fetchWidget(), R_COLOR_ACCENT))
        assertEquals(accent, color(onNodeWithTag("danger-switch").fetchWidget(), R_COLOR_ACCENT))
    }

    @Test
    fun choosingALookOrAThemeChangesRavensAndTheColorsFollow() = runRavenTest {
        startThemes()
        // At start: Raven's dark look, with ocean.xml over it.
        assertEquals(R_LOOK_RAVEN_DARK, Rlook_get())
        assertEquals("Ocean", themeName())
        assertTrue(RavenTheme.themeNames.containsAll(listOf("Ocean", "Paper", "Tweaks")))
        onNodeWithTag("looks").assertSelectedIndex(0)
        onNodeWithTag("themes").assertSelectedIndex(RavenTheme.themeNames.indexOf("Ocean"))
        assertEquals(Color(0xFFDCE7F5), themeColor(R_COLOR_TEXT))
        assertColorsFollowTheAppTheme(danger = Color(0xFFFB7185))

        // A look: Ocean names its look, so it gives way to the look's own theme.
        onNodeWithTag("looks").performSelection(7)
        waitForIdle()
        assertEquals(R_LOOK_WINDOWS_LIGHT, Rlook_get())
        assertNotEquals("Ocean", themeName())
        onNodeWithTag("themes").assertSelectedIndex(-1)
        assertColorsFollowTheAppTheme()

        // A theme file.
        onNodeWithTag("themes").performSelection(RavenTheme.themeNames.indexOf("Paper"))
        waitForIdle()
        assertEquals("Paper", themeName())
        assertEquals(Color(0xFF2B2620), themeColor(R_COLOR_TEXT))
        assertColorsFollowTheAppTheme(danger = Color(0xFFB91C1C))

        // Tweaks names no look: it stays over the next one.
        onNodeWithTag("themes").performSelection(RavenTheme.themeNames.indexOf("Tweaks"))
        waitForIdle()
        assertEquals("Tweaks", themeName())
        onNodeWithTag("looks").performSelection(0)
        waitForIdle()
        assertEquals(R_LOOK_RAVEN_DARK, Rlook_get())
        assertEquals("Tweaks", themeName())
        onNodeWithTag("themes").assertSelectedIndex(RavenTheme.themeNames.indexOf("Tweaks"))
        assertColorsFollowTheAppTheme()
    }

    @Test
    fun thePickerSetsTheAccentWhichSurvivesALook() = runRavenTest {
        startThemes()
        val violet = Color(0xFF8B5CF6)
        onNodeWithTag("accent").performColorChange(violet)
        waitForIdle()
        assertEquals(violet, themeColor(R_COLOR_ACCENT))
        onNodeWithTag("looks").performSelection(lookChoices.indexOfFirst { it.look == Look.Gnome && !it.dark })
        waitForIdle()
        assertEquals(violet, themeColor(R_COLOR_ACCENT))
    }

    @Test
    fun saveWritesTheThemeInUse() = runRavenTest {
        startThemes()
        onNodeWithText("Save as my-theme.xml").performClick()
        waitForIdle()
        onNodeWithText("Written: my-theme.xml (in the working folder)").assertExists()
        val saved = checkNotNull(readTextFile(savePath)) { "nothing written at $savePath" }
        assertTrue("Name=\"Mine\"" in saved, saved)
    }

    @Test
    fun theCardsKeepTheirOwnThemes() = runRavenTest {
        startThemes()
        assertEquals("Paper", Rwidget_get_theme(onNodeWithTag("paper card").fetchWidget()).toRavenString())
        assertEquals("GlassDark", Rwidget_get_theme(onNodeWithTag("glass card").fetchWidget()).toRavenString())
        onNodeWithTag("themes").performSelection(RavenTheme.themeNames.indexOf("Tweaks"))
        waitForIdle()
        assertEquals("Paper", Rwidget_get_theme(onNodeWithTag("paper card").fetchWidget()).toRavenString())
    }

    @Test
    fun theThemedCardsFillTheColumnAsTheOthersDo() = runRavenTest {
        startThemes()
        val paper = onNodeWithTag("paper card").fetchWidget()
        val glass = onNodeWithTag("glass card").fetchWidget()
        // In the cards' column itself, as wide as the controls card above them.
        val column = Rwidget_get_parent(paper)
        assertEquals(column, Rwidget_get_parent(glass))
        val width = width(Rwidget_get_child(column, 0))
        assertEquals(width, width(paper))
        assertEquals(width, width(glass))
    }

    private fun width(widget: Rid): Float = memScoped {
        val width = alloc<FloatVar>()
        Rwidget_get_rect(widget, null, null, width.ptr, null)
        width.value
    }

    @Test
    fun theNotesAreReadAgainWhenTheFileChanges() = runRavenTest {
        writeNotes("# Notes\n\nThe first version.")
        startThemes(notes = notesPath)
        onNodeWithText("first version", substring = true).assertExists()

        writeNotes("# Notes\n\nThe second version.")
        // The sample looks at the file every half second.
        repeat(20) {
            usleep(100_000u)
            frame()
        }
        waitForIdle()
        onNodeWithText("second version", substring = true).assertExists()
        onNodeWithText("first version", substring = true).assertDoesNotExist()
    }

    @Test
    fun theNotesOfTheCExampleAreShown() = runRavenTest {
        startThemes()
        onNodeWithText("Open the documentation", substring = true).assertExists()
    }

    @Test
    fun theDocsLinkGivesTheCExamplesStatusAndOtherLinksOpen() {
        val opened = mutableListOf<String>()
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        assertEquals("A link of the Markdown text fired the action \"themes.docs\".", followLink(DOCS_LINK, uriHandler))
        assertEquals(emptyList(), opened, "the docs link is the sample's own")
        assertNull(followLink("https://example.org", uriHandler))
        assertEquals(listOf("https://example.org"), opened)
        assertTrue(readTextFile("$EXAMPLE_DIR/notes.md")!!.contains("($DOCS_LINK)"))
    }

    @Test
    fun theLooksAreTheCExamples() {
        assertEquals(16, lookChoices.size)
        assertEquals(LookChoice("Raven dark", Look.Raven, true), lookChoices[0])
        assertEquals(LookChoice("Windows light", Look.Windows, false), lookChoices[7])
        assertEquals(LookChoice("macOS 26 glass light", Look.MacosGlass, false), lookChoices[15])
    }

    private fun writeNotes(text: String) {
        val file = checkNotNull(fopen(notesPath, "w")) { "can't write $notesPath" }
        try {
            fputs(text, file)
        } finally {
            fclose(file)
        }
    }
}
