package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rtext_input_get_selection
import raven.cinterop.Rtext_input_get_text
import raven.compose.foundation.layout.Row
import raven.compose.foundation.text.input.TextFieldBuffer
import raven.compose.foundation.text.input.TextFieldState
import raven.compose.foundation.text.input.clearText
import raven.compose.foundation.text.input.rememberTextFieldState
import raven.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import raven.compose.ui.Modifier
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyShortcut
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.text.TextRange
import raven.compose.ui.text.input.TextFieldValue
import kotlinx.cinterop.toKString
import kotlin.test.Test
import kotlin.test.assertEquals

/** TextFieldValue, TextFieldState and BasicTextField over Raven's input selection (spec section 6, Text). */
class TextFieldValueTest {
    /** The field's text and selection as Raven has them (code points). */
    private fun RavenTestScope.raven(tag: String): Pair<String, Pair<Int, Int>> = memScoped {
        val widget = onNodeWithTag(tag).fetchWidget()
        val start = alloc<IntVar>()
        val end = alloc<IntVar>()
        Rtext_input_get_selection(widget, start.ptr, end.ptr)
        (Rtext_input_get_text(widget)?.toKString() ?: "") to (start.value to end.value)
    }

    @Test
    fun anAppThatUpperCasesKeepsTheCaretWhereItWas() = runRavenTest {
        var value by mutableStateOf(TextFieldValue("abc", TextRange(1)))
        val seen = mutableListOf<TextFieldValue>()
        setContent {
            TextField(value, { seen += it; value = it.copy(text = it.text.uppercase()) }, Modifier.testTag("field"))
        }
        assertEquals("abc" to (1 to 1), raven("field"))
        // focused by a click (which puts the caret where it clicks), then the app puts it after the a
        onNodeWithTag("field").performClick()
        value = TextFieldValue("abc", TextRange(1))
        waitForIdle()
        seen.clear()
        onNodeWithTag("field").performTextInput("x")
        assertEquals(TextFieldValue("axbc", TextRange(2)), seen.last())
        assertEquals("AXBC" to (2 to 2), raven("field"), "rewritten, the caret kept after the x")
    }

    @Test
    fun movingTheCaretIsReported() = runRavenTest {
        var value by mutableStateOf(TextFieldValue("hello", TextRange(5)))
        setContent { TextField(value, { value = it }, Modifier.testTag("field")) }
        onNodeWithTag("field").performTextInput("!")
        onNodeWithTag("field").performKeyPress(KeyShortcut(Key.DirectionLeft))
        assertEquals(TextFieldValue("hello!", TextRange(5)), value)
        onNodeWithTag("field").performKeyPress(KeyShortcut(Key.DirectionLeft, shift = true))
        assertEquals(TextRange(5, 4), value.selection, "a selection made backwards")
        // the app selects
        value = TextFieldValue("hello!", TextRange(0, 5))
        waitForIdle()
        assertEquals("hello!" to (0 to 5), raven("field"))
    }

    @Test
    fun selectionsAreUtf16AsKotlinCountsThem() = runRavenTest {
        var value by mutableStateOf(TextFieldValue("😀ab", TextRange(3)))
        setContent { TextField(value, { value = it }, Modifier.testTag("field")) }
        assertEquals(2 to 2, raven("field").second, "after the emoji and the a: two code points")
        onNodeWithTag("field").performClick()
        value = TextFieldValue("\uD83D\uDE00ab", TextRange(3))
        waitForIdle()
        onNodeWithTag("field").performTextInput("x")
        assertEquals(TextFieldValue("😀axb", TextRange(4)), value)
    }

    @Test
    fun aTextFieldStateFollowsTheFieldAndDrivesIt() = runRavenTest {
        lateinit var state: TextFieldState
        setContent {
            state = rememberTextFieldState("hello")
            TextField(state, Modifier.testTag("field"))
        }
        assertEquals("hello" to (5 to 5), raven("field"))
        onNodeWithTag("field").performTextInput("!")
        assertEquals("hello!", state.text.toString())
        assertEquals(TextRange(6), state.selection)
        state.edit {
            replace(0, 5, "HELLO")
            selection = TextRange(1, 3)
        }
        waitForIdle()
        assertEquals("HELLO!" to (1 to 3), raven("field"))
        state.setTextAndPlaceCursorAtEnd("bye")
        waitForIdle()
        assertEquals("bye" to (3 to 3), raven("field"))
        state.clearText()
        waitForIdle()
        assertEquals("" to (0 to 0), raven("field"))
    }

    @Test
    fun theBufferMovesTheSelectionWithItsEdits() {
        val state = TextFieldState("abcdef", TextRange(4))
        state.edit {
            insert(0, "XY")
            assertEquals(TextRange(6), selection)
            delete(2, 4)
            assertEquals(TextRange(4), selection)
            append("!")
            assertEquals("XYcdef!", toString())
            selectAll()
        }
        assertEquals("XYcdef!", state.text.toString())
        assertEquals(TextRange(0, 7), state.selection)
        state.edit { placeCursorBeforeCharAt(2) }
        assertEquals(TextRange(2), state.selection)
        assertEquals(true, (state.startEditForTest()).contentEquals("XYcdef!"))
    }

    private fun TextFieldState.startEditForTest(): TextFieldBuffer {
        var buffer: TextFieldBuffer? = null
        edit { buffer = this }
        return buffer!!
    }

    @Test
    fun aBasicTextFieldIsComposedInItsDecorationBox() = runRavenTest {
        var text by mutableStateOf("")
        setContent {
            BasicTextField(text, { text = it }, Modifier.testTag("field"), decorationBox = { inner ->
                Row(Modifier.testTag("box")) {
                    Text("Search: ", Modifier.testTag("label"))
                    inner()
                }
            })
        }
        onNodeWithTag("box").assertExists()
        onNodeWithTag("label").assertExists()
        onNodeWithTag("field").performTextInput("raven")
        assertEquals("raven", text)
    }

    @Test
    fun aBasicTextFieldOverAState() = runRavenTest {
        lateinit var state: TextFieldState
        setContent {
            state = rememberTextFieldState("x")
            BasicTextField(state, Modifier.testTag("stated"))
        }
        onNodeWithTag("stated").performTextInput("y")
        assertEquals("xy", state.text.toString())
    }
}
