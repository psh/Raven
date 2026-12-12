@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_COLOR_PANEL
import raven.cinterop.R_ROLE_CHECKBOX
import raven.cinterop.Rwidget_get_accessible_role
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_color
import raven.compose.foundation.gestures.Orientation
import raven.compose.foundation.gestures.draggable
import raven.compose.foundation.gestures.rememberDraggableState
import raven.compose.foundation.interaction.DragInteraction
import raven.compose.foundation.interaction.FocusInteraction
import raven.compose.foundation.interaction.HoverInteraction
import raven.compose.foundation.interaction.Interaction
import raven.compose.foundation.interaction.MutableInteractionSource
import raven.compose.foundation.interaction.PressInteraction
import raven.compose.foundation.interaction.collectIsHoveredAsState
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.semantics.Role
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Interaction sources fed from Raven's events, and the default indication (spec section 6, Interaction and semantics). */
class InteractionTest {
    /** Records what [source] emits, as the composition collects it. */
    private class Recorder(val source: MutableInteractionSource = MutableInteractionSource()) {
        val seen = ArrayList<Interaction>()
        val kinds: List<String> get() = seen.map { it::class.simpleName!! }
    }

    private fun RavenTestScope.record(recorder: Recorder, content: @androidx.compose.runtime.Composable () -> Unit) = setContent {
        LaunchedEffect(recorder) { recorder.source.interactions.collect { recorder.seen += it } }
        content()
    }

    @Test
    fun aClickableEmitsHoverAndPress() = runRavenTest {
        val r = Recorder()
        var clicks = 0
        record(r) { Box(Modifier.size(100.dp).testTag("box").clickable(r.source, LocalIndication.current) { clicks++ }) }
        onNodeWithTag("box").performMouseInput {
            moveTo(center)
            press()
            release()
            exit()
        }
        waitForIdle()
        assertEquals(listOf("Enter", "Press", "Release", "Exit"), r.kinds)
        assertEquals(1, clicks)
        val release = r.seen[2] as PressInteraction.Release
        assertTrue(release.press === r.seen[1], "the release ends its press")
    }

    @Test
    fun aPressReleasedOutsideIsCancelled() = runRavenTest {
        val r = Recorder()
        var clicks = 0
        record(r) { Box(Modifier.size(100.dp).testTag("box").clickable(r.source, null) { clicks++ }) }
        onNodeWithTag("box").performMouseInput {
            moveTo(center)
            press()
            moveTo(Offset(300f, 300f))
            release()
        }
        waitForIdle()
        assertTrue("Cancel" in r.kinds && "Release" !in r.kinds, "${r.kinds}")
        assertEquals(0, clicks)
    }

    @Test
    fun theDefaultIndicationShadesWhileHoveredOrPressed() = runRavenTest {
        setContent {
            Column {
                Box(Modifier.size(100.dp).testTag("shaded").clickable { })
                Box(Modifier.size(100.dp).testTag("plain").clickable(null, null) { })
            }
        }
        val node = onNodeWithTag("shaded").fetchNode()
        assertEquals(1, node.decorationWidgets.size, "the indication's layer")
        assertEquals(0, onNodeWithTag("plain").fetchNode().decorationWidgets.size, "indication = null: none")
        val shade = Rwidget_get_child(node.decorationWidgets.single(), 1)
        fun alpha(): Float = memScoped {
            val r = alloc<FloatVar>()
            val g = alloc<FloatVar>()
            val b = alloc<FloatVar>()
            val a = alloc<FloatVar>()
            Rwidget_get_color(shade, R_COLOR_PANEL, r.ptr, g.ptr, b.ptr, a.ptr)
            a.value
        }
        assertEquals(0f, alpha())
        onNodeWithTag("shaded").performMouseInput { moveTo(center) }
        waitForIdle()
        val hovered = alpha()
        assertTrue(hovered > 0f, "a shade while hovered")
        onNodeWithTag("shaded").performMouseInput { press() }
        waitForIdle()
        assertTrue(alpha() > 0f)
        onNodeWithTag("shaded").performMouseInput {
            release()
            exit()
        }
        waitForIdle()
        assertEquals(0f, alpha(), "none once left")
    }

    @Test
    fun oneSourceSharedByTwoComposables() = runRavenTest {
        val source = MutableInteractionSource()
        var hovered = false
        setContent {
            val isHovered by source.collectIsHoveredAsState()
            hovered = isHovered
            Column {
                Box(Modifier.size(50.dp).testTag("a").hoverable(source))
                Button({}, Modifier.testTag("b"), interactionSource = source) { Text("B") }
            }
        }
        onNodeWithTag("a").performMouseInput { moveTo(center) }
        waitForIdle()
        assertTrue(hovered)
        onNodeWithTag("b").performMouseInput { moveTo(center) }
        waitForIdle()
        assertTrue(hovered, "now over the button")
        onNodeWithTag("b").performMouseInput { exit() }
        waitForIdle()
        assertEquals(false, hovered)
    }

    @Test
    fun aTextFieldEmitsItsFocus() = runRavenTest {
        val r = Recorder()
        record(r) {
            Column {
                TextField("", {}, Modifier.testTag("field"), interactionSource = r.source)
                TextField("", {}, Modifier.testTag("other"))
            }
        }
        onNodeWithTag("field").performClick()
        onNodeWithTag("other").performClick()
        waitForIdle()
        val focus = r.seen.filterIsInstance<FocusInteraction.Focus>().single()
        assertTrue(r.seen.any { it is FocusInteraction.Unfocus && it.focus === focus })
    }

    @Test
    fun aDragEmitsItsStartAndStop() = runRavenTest {
        val r = Recorder()
        record(r) {
            Box(Modifier.size(200.dp).testTag("drag").draggable(rememberDraggableState { }, Orientation.Horizontal, interactionSource = r.source))
        }
        onNodeWithTag("drag").performMouseInput {
            moveTo(Offset(20f, 20f))
            press()
            moveTo(Offset(120f, 20f))
            release()
        }
        waitForIdle()
        val start = r.seen.filterIsInstance<DragInteraction.Start>().single()
        assertTrue(r.seen.any { it is DragInteraction.Stop && it.start === start }, "${r.kinds}")
    }

    @Test
    fun aClickablesRoleIsItsAccessibleRole() = runRavenTest {
        setContent { Box(Modifier.size(20.dp).testTag("box").clickable(role = Role.Checkbox) { }) }
        assertEquals(R_ROLE_CHECKBOX, Rwidget_get_accessible_role(onNodeWithTag("box").fetchWidget()))
    }

    @Test
    fun aDisabledClickableEmitsNothing() = runRavenTest {
        val r = Recorder()
        record(r) { Box(Modifier.size(100.dp).testTag("box").clickable(r.source, null, enabled = false) { }) }
        onNodeWithTag("box").performMouseInput {
            moveTo(center)
            press()
            release()
        }
        waitForIdle()
        assertEquals(emptyList(), r.kinds)
    }
}
