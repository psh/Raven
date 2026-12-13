package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.RKey
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_A
import raven.cinterop.R_KEY_ENTER
import raven.cinterop.R_TRUE
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.foundation.layout.Column
import raven.compose.foundation.text.KeyboardActions
import raven.compose.ui.Modifier
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyEventType
import raven.compose.ui.input.key.onKeyEvent
import raven.compose.ui.input.key.onPreviewKeyEvent
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import kotlin.test.Test
import kotlin.test.assertEquals

/** onPreviewKeyEvent (spec section 6, Keys and tooltips): before the focused widget, outer first. */
class PreviewKeyTest {
    private fun RavenTestScope.press(tag: String, key: RKey) {
        val window = Rwidget_get_window(onNodeWithTag(tag).fetchWidget())
        Rwindow_inject_key(window, key, R_TRUE, 0u)
        Rwindow_inject_key(window, key, R_FALSE, 0u)
        waitForIdle()
    }

    @Test
    fun enterIsCaughtBeforeATextField() = runRavenTest {
        val seen = mutableListOf<String>()
        var done = 0
        setContent {
            TextField(
                "", {},
                Modifier.testTag("field").onPreviewKeyEvent { if (it.key == Key.Enter && it.type == KeyEventType.KeyDown) { seen += "preview"; true } else false },
                keyboardActions = KeyboardActions(onDone = { done++ }),
            )
        }
        onNodeWithTag("field").performTextInput("x")
        press("field", R_KEY_ENTER)
        assertEquals(listOf("preview"), seen)
        assertEquals(0, done, "consumed before the field committed")
    }

    @Test
    fun aParentPreviewsBeforeItsChild() = runRavenTest {
        val seen = mutableListOf<String>()
        var stop by mutableStateOf(false)
        setContent {
            Column(Modifier.onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown) seen += "parent"; stop && it.type == KeyEventType.KeyDown }) {
                TextField("", {}, Modifier.testTag("field").onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown) seen += "child"; false })
            }
        }
        onNodeWithTag("field").performTextInput("x")
        press("field", R_KEY_A)
        assertEquals(listOf("parent", "child"), seen)
        seen.clear()
        stop = true
        waitForIdle()
        press("field", R_KEY_A)
        assertEquals(listOf("parent"), seen, "the parent consumed it: the child never saw it")
    }

    @Test
    fun anUnconsumedKeyReachesOnKeyEventAsBefore() = runRavenTest {
        val seen = mutableListOf<String>()
        setContent {
            Column(Modifier.onKeyEvent { if (it.key == Key.A && it.type == KeyEventType.KeyDown) seen += "bubbled"; false }) {
                Button({}, Modifier.testTag("button").onPreviewKeyEvent { if (it.key == Key.A && it.type == KeyEventType.KeyDown) seen += "preview"; false }) { Text("Go") }
            }
        }
        onNodeWithTag("button").performClick()
        press("button", R_KEY_A)
        assertEquals(listOf("preview", "bubbled"), seen, "previewed, then bubbled up as before")
    }

}
