@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.diffview

import kotlinx.cinterop.toKString
import raven.cinterop.R_DIFF_IGNORE_CASE
import raven.cinterop.R_DIFF_IGNORE_SPACE
import raven.cinterop.R_DIFF_LEFT
import raven.cinterop.R_DIFF_ROW_NOTE
import raven.cinterop.R_DIFF_VIEW_SPLIT
import raven.cinterop.R_DIFF_VIEW_UNIFIED
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rdiff_view_get_change_count
import raven.cinterop.Rdiff_view_get_context
import raven.cinterop.Rdiff_view_get_current_change
import raven.cinterop.Rdiff_view_get_flags
import raven.cinterop.Rdiff_view_get_mode
import raven.cinterop.Rdiff_view_get_row
import raven.cinterop.Rdiff_view_get_row_count
import raven.cinterop.Rdiff_view_get_row_text
import raven.cinterop.Rid
import raven.cinterop.Rlabel_get_text
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The diff view sample, headless: the two versions of server.c, and each control of the bar. */
class DiffViewSampleTest {
    private fun RavenTestScope.diff(): Rid = onNodeWithTag("diff").fetchWidget()

    private fun RavenTestScope.status(): String = Rlabel_get_text(onNodeWithTag("status").fetchWidget()).toRavenString()

    private fun notes(view: Rid): List<String> =
        (0 until Rdiff_view_get_row_count(view)).filter { Rdiff_view_get_row(view, it, null, null) == R_DIFF_ROW_NOTE }.map {
            Rdiff_view_get_row_text(view, it, R_DIFF_LEFT)?.toKString().orEmpty()
        }

    @Test
    fun theTwoVersionsSideBySideWithTheReviewNote() = runRavenTest {
        setContent { DiffViewSample() }
        val view = diff()
        val count = Rdiff_view_get_change_count(view)
        assertTrue(count > 1, "server.c changed in several places: $count")
        assertEquals("$count changes", status())
        assertEquals(R_DIFF_VIEW_SPLIT, Rdiff_view_get_mode(view))
        assertEquals(3, Rdiff_view_get_context(view))
        assertEquals(listOf(ReviewNote.text), notes(view))
    }

    @Test
    fun theSwitchesAndTheContextReachTheView() = runRavenTest {
        setContent { DiffViewSample() }
        val view = diff()
        onNodeWithTag("split").performClick()
        onNodeWithTag("spaces").performClick()
        waitForIdle()
        assertEquals(R_DIFF_VIEW_UNIFIED, Rdiff_view_get_mode(view))
        assertEquals(R_DIFF_IGNORE_SPACE, Rdiff_view_get_flags(view))
        onNodeWithTag("case").performClick()
        waitForIdle()
        assertEquals(R_DIFF_IGNORE_SPACE or R_DIFF_IGNORE_CASE, Rdiff_view_get_flags(view))
        onNodeWithTag("context").performSelection(1)
        waitForIdle()
        assertEquals(10, Rdiff_view_get_context(view))
        onNodeWithTag("context").performSelection(2)
        waitForIdle()
        assertEquals(-1, Rdiff_view_get_context(view), "every line")
    }

    @Test
    fun nextAndPreviousGoRoundTheChanges() = runRavenTest {
        setContent { DiffViewSample() }
        val view = diff()
        val count = Rdiff_view_get_change_count(view)
        onNodeWithTag("next").performClick()
        assertEquals("Change 1 of $count", status())
        onNodeWithTag("next").performClick()
        assertEquals(1, Rdiff_view_get_current_change(view))
        assertEquals("Change 2 of $count", status())
        onNodeWithTag("previous").performClick()
        onNodeWithTag("previous").performClick()
        assertEquals("Change $count of $count", status(), "before the first: the last")
        onNodeWithTag("next").performClick()
        assertEquals("Change 1 of $count", status(), "after the last: the first")
    }

    @Test
    fun aClickedLineIsWrittenInTheStatusAndNoted() = runRavenTest {
        setContent { DiffViewSample() }
        // Every line in one column: a line of both versions under the pointer.
        onNodeWithTag("split").performClick()
        onNodeWithTag("context").performSelection(2)
        waitForIdle()
        val view = diff()
        val rect = widgetRect(view)
        Rwindow_inject_mouse_move(Rwidget_get_window(view), rect.x + rect.width * 0.6f, rect.y + rect.height * 0.3f)
        Rwindow_inject_mouse_button(Rwidget_get_window(view), R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(Rwidget_get_window(view), R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        val written = status().substringAfter("  -  ", "")
        assertTrue(Regex("(left|right) line \\d+").matches(written), status())
        assertEquals(listOf(ReviewNote.text, "A note on $written").sorted(), notes(view).sorted())
    }

    @Test
    fun theStatusSaysWhatThePartsAre() {
        assertEquals("right line 12 (its number)", clickedLine(raven.compose.foundation.DiffSide.Right, 12, true))
        assertEquals("left line 3", clickedLine(raven.compose.foundation.DiffSide.Left, 3, false))
    }
}
