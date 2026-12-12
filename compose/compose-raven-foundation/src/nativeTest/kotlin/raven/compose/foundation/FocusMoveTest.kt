@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_TRUE
import raven.cinterop.Rwidget_is_focusable
import raven.compose.foundation.layout.Column
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.focus.FocusDirection
import raven.compose.ui.focus.FocusManager
import raven.compose.ui.focus.FocusRequester
import raven.compose.ui.focus.focusProperties
import raven.compose.ui.focus.focusRequester
import raven.compose.ui.layoutWarningSink
import raven.compose.ui.platform.LocalFocusManager
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** FocusManager.moveFocus and focusProperties (spec section 6, Interaction and semantics). */
class FocusMoveTest {
    @Test
    fun moveFocusGoesInTabsOrderAndWraps() = runRavenTest {
        lateinit var focusManager: FocusManager
        val first = FocusRequester()
        setContent {
            focusManager = LocalFocusManager.current
            Column {
                TextField("", {}, Modifier.testTag("a").focusRequester(first))
                TextField("", {}, Modifier.testTag("b"))
                TextField("", {}, Modifier.testTag("c"))
            }
        }
        first.requestFocus()
        waitForIdle()
        assertTrue(focusManager.moveFocus(FocusDirection.Next))
        onNodeWithTag("b").assertIsFocused()
        assertTrue(focusManager.moveFocus(FocusDirection.Next))
        assertTrue(focusManager.moveFocus(FocusDirection.Next))
        onNodeWithTag("a").assertIsFocused()
        assertTrue(focusManager.moveFocus(FocusDirection.Previous))
        onNodeWithTag("c").assertIsFocused()
    }

    @Test
    fun aDirectionRavenHasNotMovesNothing() = runRavenTest {
        lateinit var focusManager: FocusManager
        val first = FocusRequester()
        val warnings = mutableListOf<String>()
        val sink = layoutWarningSink
        layoutWarningSink = { warnings += it }
        try {
            setContent {
                focusManager = LocalFocusManager.current
                Column {
                    TextField("", {}, Modifier.testTag("a").focusRequester(first))
                    TextField("", {}, Modifier.testTag("b"))
                }
            }
            first.requestFocus()
            waitForIdle()
            assertFalse(focusManager.moveFocus(FocusDirection.Down))
            onNodeWithTag("a").assertIsFocused()
        } finally {
            layoutWarningSink = sink
        }
        // warned once a process, so an earlier test may have had it; nothing else was said
        assertTrue(warnings.all { "moveFocus(Down)" in it }, "$warnings")
    }

    @Test
    fun canFocusFalseSkipsAWidgetAndGivesItBackItsOwn() = runRavenTest {
        lateinit var focusManager: FocusManager
        var skipped by mutableStateOf(true)
        val first = FocusRequester()
        setContent {
            focusManager = LocalFocusManager.current
            Column {
                TextField("", {}, Modifier.testTag("a").focusRequester(first))
                Checkbox(false, {}, Modifier.testTag("box").then(if (skipped) Modifier.focusProperties { canFocus = false } else Modifier))
                TextField("", {}, Modifier.testTag("c"))
            }
        }
        val box = onNodeWithTag("box").fetchWidget()
        assertFalse(Rwidget_is_focusable(box) == R_TRUE)
        first.requestFocus()
        waitForIdle()
        focusManager.moveFocus(FocusDirection.Next)
        onNodeWithTag("c").assertIsFocused()

        skipped = false
        waitForIdle()
        assertEquals(R_TRUE, Rwidget_is_focusable(box), "a checkbox's own")
        first.requestFocus()
        waitForIdle()
        focusManager.moveFocus(FocusDirection.Next)
        onNodeWithTag("box").assertIsFocused()
    }

    @Test
    fun canFocusFalseWinsOverFocusable() = runRavenTest {
        setContent {
            Column {
                raven.compose.foundation.layout.Box(Modifier.testTag("box").focusProperties { canFocus = false }.focusable())
            }
        }
        assertFalse(Rwidget_is_focusable(onNodeWithTag("box").fetchWidget()) == R_TRUE)
    }
}
