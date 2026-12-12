package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_ENTER
import raven.cinterop.R_RETURN_KEY_NEXT
import raven.cinterop.R_RETURN_KEY_SEARCH
import raven.cinterop.R_TEXT_INPUT_TYPE_EMAIL
import raven.cinterop.R_TEXT_INPUT_TYPE_NUMBER
import raven.cinterop.R_TRUE
import raven.cinterop.Rtext_input_get_input_type
import raven.cinterop.Rtext_input_get_return_key
import raven.cinterop.Rtext_input_get_spell_check
import raven.cinterop.Rtext_input_is_password
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.foundation.layout.Column
import raven.compose.foundation.text.KeyboardActions
import raven.compose.foundation.text.KeyboardOptions
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.text.input.ImeAction
import raven.compose.ui.text.input.KeyboardType
import kotlin.test.Test
import kotlin.test.assertEquals

/** KeyboardOptions and KeyboardActions on a TextField (spec section 6, Text). */
class KeyboardOptionsTest {
    private fun RavenTestScope.enter(tag: String) {
        val window = Rwidget_get_window(onNodeWithTag(tag).fetchWidget())
        Rwindow_inject_key(window, R_KEY_ENTER, R_TRUE, 0u)
        Rwindow_inject_key(window, R_KEY_ENTER, R_FALSE, 0u)
        waitForIdle()
    }

    @Test
    fun theOptionsReachRaven() = runRavenTest {
        var options by mutableStateOf(KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Search, autoCorrectEnabled = true))
        setContent { TextField("", {}, Modifier.testTag("field"), keyboardOptions = options) }
        val field = onNodeWithTag("field").fetchWidget()
        assertEquals(R_TEXT_INPUT_TYPE_EMAIL, Rtext_input_get_input_type(field))
        assertEquals(R_RETURN_KEY_SEARCH, Rtext_input_get_return_key(field))
        assertEquals(R_TRUE, Rtext_input_get_spell_check(field))
        assertEquals(R_FALSE, Rtext_input_is_password(field))

        options = options.copy(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next, autoCorrectEnabled = false)
        waitForIdle()
        assertEquals(R_TEXT_INPUT_TYPE_NUMBER, Rtext_input_get_input_type(field))
        assertEquals(R_RETURN_KEY_NEXT, Rtext_input_get_return_key(field))
        assertEquals(R_FALSE, Rtext_input_get_spell_check(field))
        assertEquals(R_TRUE, Rtext_input_is_password(field), "a password type hides the text")
    }

    @Test
    fun enterRunsTheCallbackTheActionNames() = runRavenTest {
        var action by mutableStateOf(ImeAction.Go)
        val ran = mutableListOf<String>()
        setContent {
            TextField(
                "", {}, Modifier.testTag("field"),
                keyboardOptions = KeyboardOptions(imeAction = action),
                keyboardActions = KeyboardActions(
                    onDone = { ran += "done" }, onGo = { ran += "go" }, onSearch = { ran += "search" }, onSend = { ran += "send" },
                ),
            )
        }
        onNodeWithTag("field").performTextInput("x")
        for (a in listOf(ImeAction.Go, ImeAction.Search, ImeAction.Send, ImeAction.Done, ImeAction.Default)) {
            action = a
            waitForIdle()
            enter("field")
        }
        assertEquals(listOf("go", "search", "send", "done", "done"), ran)
    }

    @Test
    fun nextAndPreviousMoveTheFocusWithNoCallback() = runRavenTest {
        setContent {
            Column {
                TextField("", {}, Modifier.testTag("a"), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                TextField("", {}, Modifier.testTag("b"), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Previous))
            }
        }
        onNodeWithTag("a").performTextInput("x")
        enter("a")
        onNodeWithTag("b").assertIsFocused()
        enter("b")
        onNodeWithTag("a").assertIsFocused()
    }

    @Test
    fun aCallbackCanStillDoTheDefault() = runRavenTest {
        val ran = mutableListOf<String>()
        setContent {
            Column {
                TextField(
                    "", {}, Modifier.testTag("a"),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { ran += "next"; defaultKeyboardAction(ImeAction.Next) }),
                )
                TextField("", {}, Modifier.testTag("b"))
            }
        }
        onNodeWithTag("a").performTextInput("x")
        enter("a")
        assertEquals(listOf("next"), ran)
        onNodeWithTag("b").assertIsFocused()
    }

    @Test
    fun onAnyRunsForEveryAction() = runRavenTest {
        val ran = mutableListOf<String>()
        setContent {
            TextField("", {}, Modifier.testTag("f"), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions { ran += "any" })
        }
        onNodeWithTag("f").performTextInput("x")
        enter("f")
        assertEquals(listOf("any"), ran)
    }
}
