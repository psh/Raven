package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.toKString
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_ENTER
import raven.cinterop.R_KEY_ESCAPE
import raven.cinterop.R_TRUE
import raven.cinterop.RKey
import raven.cinterop.Rtext_editor_get_text
import raven.cinterop.Rtext_editor_is_completing
import raven.cinterop.Rwidget_get_tooltip
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** CodeEditor's find and replace, folding, several cursors, completions that insert, and hover (0417). */
class CodeEditorToolsTest {
    private fun RavenTestScope.editorText(): String = Rtext_editor_get_text(onNodeWithTag("editor").fetchWidget()).toRavenString()

    private fun RavenTestScope.press(key: RKey) {
        val window = Rwidget_get_window(onNodeWithTag("editor").fetchWidget())
        Rwindow_inject_key(window, key, R_TRUE, 0u)
        Rwindow_inject_key(window, key, R_FALSE, 0u)
    }

    private fun pos(line: Int, column: Int) = TextPosition(line, column)

    @Test
    fun searchFindsMatchesAndReplacesThem() = runRavenTest {
        var text by mutableStateOf("one two one three one")
        val state = CodeEditorState()
        setContent { CodeEditor(text, { text = it }, Modifier.fillMaxSize().testTag("editor"), state = state) }
        state.search = EditorSearch("one")
        waitForIdle()
        assertEquals(EditorSearch("one"), state.search)
        assertEquals(3, state.matchCount)
        assertEquals(-1, state.matchIndex, "setting the search doesn't move the selection")

        assertTrue(state.findNext())
        assertEquals(EditorSelection(pos(0, 0), pos(0, 3)), state.selection)
        assertEquals(0, state.matchIndex)
        assertTrue(state.findPrevious())
        assertEquals(2, state.matchIndex, "going on from the end")
        assertTrue(state.selectMatch(1))
        assertEquals(EditorSelection(pos(0, 8), pos(0, 11)), state.selection)
        assertFalse(state.selectMatch(3))

        assertTrue(state.replace("1"))
        waitForIdle()
        assertEquals("one two 1 three one", text)
        assertEquals(2, state.matchCount)

        assertEquals(2, state.replaceAll("1"))
        waitForIdle()
        assertEquals("1 two 1 three 1", text)
        assertEquals(0, state.matchCount)
        assertFalse(state.findNext())
        state.undo()
        waitForIdle()
        assertEquals("one two 1 three one", text, "one undo puts every replacement back")

        state.search = null
        waitForIdle()
        assertNull(state.search)
        assertEquals(0, state.matchCount)
    }

    @Test
    fun searchFlagsMatchCaseAndWholeWords() = runRavenTest {
        val state = CodeEditorState()
        setContent { CodeEditor("One one onerous", modifier = Modifier.fillMaxSize().testTag("editor"), state = state) }
        state.search = EditorSearch("one")
        waitForIdle()
        assertEquals(3, state.matchCount)
        state.search = EditorSearch("one", matchCase = true)
        waitForIdle()
        assertEquals(2, state.matchCount)
        state.search = EditorSearch("one", matchCase = true, wholeWord = true)
        waitForIdle()
        assertEquals(1, state.matchCount)
        assertEquals(EditorSearch("one", matchCase = true, wholeWord = true), state.search, "read back from the editor")
    }

    @Test
    fun aSearchSetBeforeTheEditorIsShownIsItsOwn() = runRavenTest {
        val state = CodeEditorState()
        state.search = EditorSearch("b")
        setContent { CodeEditor("a b c b", modifier = Modifier.fillMaxSize().testTag("editor"), state = state) }
        waitForIdle()
        assertEquals(2, state.matchCount)
    }

    @Test
    fun theFindBarOpensOnTheSelectionAndCanBeTakenAway() = runRavenTest {
        var bar by mutableStateOf(true)
        val state = CodeEditorState()
        setContent { CodeEditor("alpha beta", modifier = Modifier.fillMaxSize().testTag("editor"), state = state, findBar = bar) }
        state.select(pos(0, 6), pos(0, 10))
        state.showFind()
        waitForIdle()
        assertTrue(state.isFindShown)
        assertEquals(EditorSearch("beta"), state.search, "the selected text is searched for, and followed")
        state.hideFind()
        waitForIdle()
        assertFalse(state.isFindShown)
        assertEquals(EditorSearch("beta"), state.search, "the search stays")

        bar = false
        waitForIdle()
        state.showFind(replace = true)
        waitForIdle()
        assertFalse(state.isFindShown, "no find bar to open")
    }

    @Test
    fun regionsFoldAndUnfold() = runRavenTest {
        var folding by mutableStateOf(true)
        val state = CodeEditorState()
        val code = "fun a() {\n    x()\n    y()\n}\nfun b() {\n    z()\n}\n"
        setContent { CodeEditor(code, modifier = Modifier.fillMaxSize().testTag("editor"), language = "Kotlin", state = state, folding = folding) }
        waitForIdle()
        assertTrue(state.fold(0))
        assertTrue(state.isFolded(0))
        assertFalse(state.isFolded(4))
        assertTrue(state.unfold(0))
        assertFalse(state.isFolded(0))
        assertFalse(state.unfold(0), "nothing folded there")

        state.foldAll()
        assertTrue(state.isFolded(0))
        assertTrue(state.isFolded(4))
        state.unfoldAll()
        assertFalse(state.isFolded(4))

        state.fold(4)
        folding = false
        waitForIdle()
        assertFalse(state.isFolded(4), "turning folding off unfolds everything")
        assertFalse(state.fold(0))
    }

    @Test
    fun severalCursorsTypeTogether() = runRavenTest {
        var text by mutableStateOf("ab ab ab")
        val state = CodeEditorState()
        setContent { CodeEditor(text, { text = it }, Modifier.fillMaxSize().testTag("editor"), state = state) }
        state.select(pos(0, 0), pos(0, 2))
        assertTrue(state.addNextOccurrence())
        assertEquals(
            listOf(EditorCursor(pos(0, 0), pos(0, 2)), EditorCursor(pos(0, 3), pos(0, 5))),
            state.cursors,
        )
        assertEquals(1, state.mainCursorIndex, "the last one added")
        assertEquals(3, state.selectAllOccurrences())
        assertEquals(3, state.cursors.size)
        state.insertText("x")
        waitForIdle()
        assertEquals("x x x", text)

        state.clearCursors()
        assertEquals(1, state.cursors.size)

        state.placeCursor(pos(0, 0))
        state.addCursor(pos(0, 2))
        state.addSelection(pos(0, 4), pos(0, 5))
        assertEquals(
            listOf(EditorCursor(pos(0, 0), pos(0, 0)), EditorCursor(pos(0, 2), pos(0, 2)), EditorCursor(pos(0, 4), pos(0, 5))),
            state.cursors,
        )
        assertTrue(state.cursors[2].hasSelection)
        assertEquals(0, state.mainCursorIndex, "added cursors leave the main one")
        state.placeCursor(pos(0, 1))
        assertEquals(listOf(EditorCursor(pos(0, 1), pos(0, 1))), state.cursors, "back to one cursor")
    }

    @Test
    fun aCompletionCanInsertAnotherText() = runRavenTest {
        var text by mutableStateOf("")
        val state = CodeEditorState()
        setContent {
            CodeEditor(
                text, { text = it }, Modifier.fillMaxSize().testTag("editor"), state = state,
                completions = { listOf(Completion("Threshold", "function", insert = "Threshold(")) },
            )
        }
        onNodeWithTag("editor").performTextInput("Thr")
        waitForIdle()
        state.showCompletions()
        press(R_KEY_ENTER)
        waitForIdle()
        assertEquals("Threshold(", text)
    }

    @Test
    fun withoutCompletionWordsOnlyTheAppsAreProposed() = runRavenTest {
        var words by mutableStateOf(true)
        val state = CodeEditorState()
        setContent {
            CodeEditor("alphabet\nalp", modifier = Modifier.fillMaxSize().testTag("editor"), state = state, completionWords = words)
        }
        val editor = onNodeWithTag("editor").fetchWidget()
        state.placeCursor(pos(1, 3))
        state.showCompletions()
        assertEquals(R_TRUE, Rtext_editor_is_completing(editor), "a name of the text")
        press(R_KEY_ESCAPE)
        words = false
        waitForIdle()
        state.placeCursor(pos(1, 3))
        state.showCompletions()
        assertEquals(R_FALSE, Rtext_editor_is_completing(editor))
    }

    @Test
    fun theTooltipIsAskedForThePositionUnderThePointer() = runRavenTest {
        var tooltips by mutableStateOf(true)
        val asked = mutableListOf<TextPosition>()
        setContent {
            CodeEditor(
                "a long first line of text to rest the pointer on", modifier = Modifier.fillMaxSize().testTag("editor"),
                lineNumbers = false,
                tooltip = if (!tooltips) null else { position ->
                    asked += position
                    "line ${position.line}"
                },
            )
        }
        val editor = onNodeWithTag("editor").fetchWidget()
        val rect = widgetRect(editor)
        Rwindow_inject_mouse_move(Rwidget_get_window(editor), rect.x + 60f, rect.y + 8f)
        waitForIdle()
        assertEquals("line 0", Rwidget_get_tooltip(editor)?.toKString())
        assertEquals(0, asked.last().line)
        assertTrue(asked.last().column > 0)

        tooltips = false
        waitForIdle()
        val before = asked.size
        Rwindow_inject_mouse_move(Rwidget_get_window(editor), rect.x + 90f, rect.y + 8f)
        waitForIdle()
        assertEquals(before, asked.size, "no handler: Raven's callback goes")
    }

    @Test
    fun commandsWithoutAnEditorAnswerNothing() {
        val state = CodeEditorState()
        assertFalse(state.findNext())
        assertFalse(state.fold(0))
        assertFalse(state.isFolded(0))
        assertEquals(0, state.replaceAll("x"))
        assertEquals(0, state.selectAllOccurrences())
        assertFalse(state.addNextOccurrence())
        state.addCursor(pos(0, 0))
        state.showFind()
    }
}
