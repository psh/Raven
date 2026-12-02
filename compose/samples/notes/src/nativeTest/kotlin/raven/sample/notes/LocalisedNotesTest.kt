package raven.sample.notes

import androidx.compose.runtime.mutableStateListOf
import raven.compose.ui.LocaleDirection
import raven.compose.ui.RavenLocale
import raven.compose.ui.Window
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The notepad in English and in Arabic: its texts, its direction, and its staggered notes. */
class LocalisedNotesTest {
    private val notes = mutableStateListOf(Note("buy milk"), Note("call Oscar"), Note("water the plants"))
    private var direction: LayoutDirection? = null

    private fun RavenTestScope.start() {
        setApplicationContent {
            Window(onCloseRequest = {}, title = "Notes") {
                direction = LocalLayoutDirection.current
                NotesApp(notes)
            }
        }
        RavenLocale.language = "en"
        waitForIdle()
    }

    private fun RavenTestScope.x(tag: String) = widgetRect(onNodeWithTag(tag).fetchWidget()).x
    private fun RavenTestScope.y(tag: String) = widgetRect(onNodeWithTag(tag).fetchWidget()).y

    @Test
    fun englishLeftToRight() = runRavenTest {
        start()
        assertEquals(LayoutDirection.Ltr, direction)
        onNodeWithText("Add").assertExists()
        onNodeWithTag("count").assertTextEquals("3 notes")
        // Staggered: the first two side by side, the first on the left; the third under the first.
        assertTrue(x("note-0") < x("note-1"))
        assertEquals(y("note-0"), y("note-1"))
        assertEquals(x("note-0"), x("note-2"))
        assertTrue(y("note-2") > y("note-0"))
    }

    @Test
    fun arabicRightToLeft() = runRavenTest {
        start()
        try {
            onNodeWithTag("language").performSelection(2)
            waitForIdle()
            assertEquals("ar", RavenLocale.language)
            assertEquals(LayoutDirection.Rtl, direction, "the language's direction")
            onNodeWithText("إضافة").assertExists()
            onNodeWithTag("count").assertTextEquals("3 ملاحظات")
            notes.removeAt(2)
            waitForIdle()
            onNodeWithTag("count").assertTextEquals("ملاحظتان")
            // The first column is on the right now.
            assertTrue(x("note-0") > x("note-1"))
            assertEquals(y("note-0"), y("note-1"))
        } finally {
            // Raven keeps the language's direction for the windows past Rshutdown.
            RavenLocale.language = "en"
            RavenLocale.layoutDirection = LocaleDirection.Auto
        }
    }
}
