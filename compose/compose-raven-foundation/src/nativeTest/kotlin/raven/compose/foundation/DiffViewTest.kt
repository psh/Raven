package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rmdir
import raven.cinterop.R_DIFF_IGNORE_CASE
import raven.cinterop.R_DIFF_IGNORE_TRAILING_SPACE
import raven.cinterop.R_DIFF_ROW_FILE
import raven.cinterop.R_DIFF_ROW_NOTE
import raven.cinterop.R_DIFF_VIEW_SPLIT
import raven.cinterop.R_DIFF_VIEW_UNIFIED
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_F7
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rdiff_view_get_context
import raven.cinterop.Rdiff_view_get_flags
import raven.cinterop.Rdiff_view_get_mode
import raven.cinterop.Rdiff_view_get_row
import raven.cinterop.Rdiff_view_get_row_count
import raven.cinterop.Rdiff_view_get_row_text
import raven.cinterop.R_DIFF_LEFT
import raven.cinterop.Rid
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** DiffView over Raven's DiffView, DiffViewState, and unifiedDiff and countChanges. */
class DiffViewTest {
    private val directory = memScoped {
        checkNotNull(mkdtemp("/tmp/compose-raven-XXXXXX".cstr.getPointer(this))) { "no temporary directory" }.toKString()
    }

    @AfterTest
    fun removeFiles() {
        remove("$directory/old.txt")
        remove("$directory/new.txt")
        rmdir(directory)
    }

    private fun write(name: String, text: String): String {
        val path = "$directory/$name"
        val file = checkNotNull(fopen(path, "w")) { "can't write $path" }
        try {
            fputs(text, file)
        } finally {
            fclose(file)
        }
        return path
    }

    private fun RavenTestScope.view(): Rid = onNodeWithTag("diff").fetchWidget()

    private fun rows(view: Rid, kind: UInt): List<String> =
        (0 until Rdiff_view_get_row_count(view)).filter { Rdiff_view_get_row(view, it, null, null) == kind }.map {
            Rdiff_view_get_row_text(view, it, R_DIFF_LEFT)?.toKString().orEmpty()
        }

    @Test
    fun eachContentIsComparedAndAChangedOneComparedAgain() = runRavenTest {
        val state = DiffViewState()
        var content by mutableStateOf<DiffContent>(DiffContent.Texts(Before, After, "before.c", "after.c"))
        setContent { DiffView(content, Modifier.size(500.dp, 300.dp).testTag("diff"), state) }
        assertEquals(2, state.changeCount)
        assertEquals(-1, state.currentChange)

        content = DiffContent.Files(write("old.txt", "one\ntwo\n"), write("new.txt", "one\n2\n"), leftName = "Before")
        waitForIdle()
        assertEquals(1, state.changeCount)

        content = DiffContent.Patch(TwoFilePatch)
        waitForIdle()
        assertEquals(2, state.changeCount, "a change in each file")
        assertEquals(2, rows(view(), R_DIFF_ROW_FILE).size, "each file under its names")

        content = DiffContent.Texts("same\n", "same\n")
        waitForIdle()
        assertEquals(0, state.changeCount)
    }

    @Test
    fun theOptionsReachRaven() = runRavenTest {
        var mode by mutableStateOf(DiffMode.Unified)
        var whitespace by mutableStateOf(DiffWhitespace.None)
        var ignoreCase by mutableStateOf(false)
        val state = DiffViewState()
        setContent {
            DiffView(
                DiffContent.Texts("a\nB  \n", "a\nb\n"), Modifier.size(500.dp, 300.dp).testTag("diff"), state,
                mode = mode, context = -1, whitespace = whitespace, ignoreCase = ignoreCase,
            )
        }
        val view = view()
        assertEquals(R_DIFF_VIEW_UNIFIED, Rdiff_view_get_mode(view))
        assertEquals(-1, Rdiff_view_get_context(view))
        assertEquals(0u, Rdiff_view_get_flags(view))
        assertEquals(1, state.changeCount)
        mode = DiffMode.Split
        whitespace = DiffWhitespace.Trailing
        ignoreCase = true
        waitForIdle()
        assertEquals(R_DIFF_VIEW_SPLIT, Rdiff_view_get_mode(view))
        assertEquals(R_DIFF_IGNORE_TRAILING_SPACE or R_DIFF_IGNORE_CASE, Rdiff_view_get_flags(view))
        frame()
        assertEquals(0, state.changeCount, "\"B  \" and \"b\" are the same line now")
    }

    @Test
    fun theStateMovesBetweenTheChanges() = runRavenTest {
        val state = DiffViewState()
        var content by mutableStateOf<DiffContent>(DiffContent.Texts(Before, After))
        setContent { DiffView(content, Modifier.size(500.dp, 300.dp).testTag("diff"), state) }
        assertEquals(0, state.nextChange())
        assertEquals(0, state.currentChange)
        assertEquals(1, state.nextChange())
        assertEquals(-1, state.nextChange(), "none after the last")
        assertEquals(0, state.previousChange())
        state.goToChange(1)
        assertEquals(1, state.currentChange)

        // F7 in the view: the state reads it as the frame settles.
        state.goToChange(0)
        Rwidget_focus(view())
        val window = Rwidget_get_window(view())
        Rwindow_inject_key(window, R_KEY_F7, R_TRUE, 0u)
        Rwindow_inject_key(window, R_KEY_F7, R_FALSE, 0u)
        waitForIdle()
        frame()
        assertEquals(1, state.currentChange)

        // A new comparison: no change gone to yet.
        content = DiffContent.Texts(After, Before)
        waitForIdle()
        assertEquals(-1, state.currentChange)
        assertEquals("", state.selectedText)
    }

    @Test
    fun theAnnotationsAreTheAppsList() = runRavenTest {
        var annotations by mutableStateOf(listOf(DiffAnnotation(DiffSide.Right, 2, "Why two?"), DiffAnnotation(DiffSide.Left, 5, "Gone")))
        setContent {
            DiffView(DiffContent.Texts(Before, After), Modifier.size(500.dp, 300.dp).testTag("diff"), context = -1, annotations = annotations)
        }
        assertEquals(listOf("Why two?", "Gone").sorted(), rows(view(), R_DIFF_ROW_NOTE).sorted())
        annotations = annotations.take(1) + DiffAnnotation(DiffSide.Right, 1, "First")
        waitForIdle()
        assertEquals(listOf("First", "Why two?"), rows(view(), R_DIFF_ROW_NOTE).sorted())
        annotations = emptyList()
        waitForIdle()
        assertEquals(emptyList(), rows(view(), R_DIFF_ROW_NOTE))
    }

    @Test
    fun aLineClickIsReported() = runRavenTest {
        val clicks = mutableListOf<Triple<DiffSide, Int, Boolean>>()
        val same = (1..40).joinToString("") { "line $it\n" }
        setContent {
            DiffView(
                DiffContent.Texts(same, same), Modifier.size(500.dp, 300.dp).testTag("diff"), context = -1,
                onLineClick = { side, line, inGutter -> clicks += Triple(side, line, inGutter) },
            )
        }
        val view = view()
        val rect = widgetRect(view)
        val window = Rwidget_get_window(view)
        fun click(x: Float, y: Float) {
            Rwindow_inject_mouse_move(window, rect.x + x, rect.y + y)
            Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
            Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
            waitForIdle()
        }
        click(rect.width * 0.6f, rect.height * 0.5f)
        assertEquals(1, clicks.size, "$clicks")
        val (side, line, inGutter) = clicks.single()
        assertEquals(DiffSide.Right, side, "a line on both sides is the right side's in one column")
        assertTrue(line in 2..40 && !inGutter, "$clicks")
        click(6f, rect.height * 0.5f)
        assertTrue(clicks.size == 2 && clicks[1].third, "the number in the gutter: $clicks")
    }

    @Test
    fun aPatchAndACountWithoutAView() {
        val patch = unifiedDiff(Before, After, "before.c", "after.c")
        assertTrue(patch.startsWith("--- before.c\n+++ after.c\n"), patch)
        assertTrue("-\treturn 1;\n+\treturn 2;\n" in patch, patch)
        assertTrue(unifiedDiff(Before, After).startsWith("--- a\n+++ b\n"), "a and b without names")
        assertEquals("", unifiedDiff(Before, Before))
        assertEquals(2, countChanges(Before, After))
        assertEquals(0, countChanges("A \n", "a\n", DiffWhitespace.Trailing, ignoreCase = true))
        assertEquals(1, countChanges("A \n", "a\n", DiffWhitespace.Trailing))
    }

    private companion object {
        // Two changes, unchanged lines between them: the printf removed, the return changed.
        val Before = "int main(void) {\n\tint x = 1;\n\tprintf(\"%d\", x);\n\tint y = 2;\n\tint z = 3;\n\treturn 1;\n}\n"
        val After = "int main(void) {\n\tint x = 1;\n\tint y = 2;\n\tint z = 3;\n\treturn 2;\n}\n"
        val TwoFilePatch = """
            diff --git a/one.txt b/one.txt
            --- a/one.txt
            +++ b/one.txt
            @@ -1,2 +1,2 @@
             same
            -old
            +new
            diff --git a/two.txt b/two.txt
            --- a/two.txt
            +++ b/two.txt
            @@ -1 +1,2 @@
             kept
            +added
        """.trimIndent() + "\n"
    }
}
