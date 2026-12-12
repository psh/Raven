package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import raven.cinterop.RAccessible
import raven.cinterop.RAccessibleInfo
import raven.cinterop.R_ROLE_GROUP
import raven.cinterop.R_ROLE_TAB
import raven.cinterop.R_TRUE
import raven.cinterop.Raccessible_describe
import raven.cinterop.Raccessible_get_child
import raven.cinterop.Raccessible_get_child_count
import raven.cinterop.Raccessible_get_root
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_accessible_name
import raven.cinterop.Rwidget_get_accessible_role
import raven.cinterop.Rwidget_get_window
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.size
import raven.compose.foundation.selection.selectable
import raven.compose.foundation.selection.selectableGroup
import raven.compose.foundation.selection.toggleable
import raven.compose.foundation.selection.triStateToggleable
import raven.compose.ui.Modifier
import raven.compose.ui.semantics.Role
import raven.compose.ui.semantics.ToggleableState
import raven.compose.ui.semantics.clearAndSetSemantics
import raven.compose.ui.semantics.semantics
import raven.compose.ui.test.isToggleable
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** selectable, toggleable, selectableGroup, merged and cleared semantics (spec section 6, Interaction and semantics). */
class SelectionTest {
    /** Whether a screen reader finds [widget] at all (not hidden, nor in a hidden parent). */
    private fun readable(widget: Rid): Boolean = memScoped {
        val info = alloc<RAccessibleInfo>()
        fun find(a: RAccessible): Boolean {
            if (Raccessible_describe(a, info.ptr) == R_TRUE && info.widget == widget) return true
            return (0 until Raccessible_get_child_count(a)).any { find(Raccessible_get_child(a, it)) }
        }
        find(Raccessible_get_root(Rwidget_get_window(widget)))
    }

    @Test
    fun selectableRowsInAGroup() = runRavenTest {
        var chosen by mutableStateOf(0)
        setContent {
            Column(Modifier.testTag("group").selectableGroup()) {
                repeat(3) { i ->
                    Box(Modifier.size(100.dp, 30.dp).testTag("row$i").selectable(selected = chosen == i, role = Role.Tab) { chosen = i }) {
                        Text("Option $i")
                    }
                }
            }
        }
        assertEquals(R_ROLE_GROUP, Rwidget_get_accessible_role(onNodeWithTag("group").fetchWidget()))
        assertEquals(R_ROLE_TAB, Rwidget_get_accessible_role(onNodeWithTag("row1").fetchWidget()))
        onNodeWithTag("row0").assertIsSelected()
        onNodeWithTag("row1").assertIsNotSelected()
        onNodeWithTag("row1").performClick()
        assertEquals(1, chosen)
        onNodeWithTag("row1").assertIsSelected()
        onNodeWithTag("row0").assertIsNotSelected()
    }

    @Test
    fun aToggleableFlipsAndReadsOnOrOff() = runRavenTest {
        var on by mutableStateOf(false)
        setContent {
            Row(Modifier.testTag("toggle").toggleable(on, role = Role.Switch) { on = it }) { Text("Wi-Fi") }
        }
        onNodeWithTag("toggle").assertIsToggleable().assertIsOff()
        onNodeWithTag("toggle").performClick()
        assertTrue(on)
        onNodeWithTag("toggle").assertIsOn()
        onNodeWithTag("toggle").assert(isToggleable())
    }

    @Test
    fun aTriStateToggleableReadsMixedAsOff() = runRavenTest {
        var state by mutableStateOf(ToggleableState.Indeterminate)
        setContent { Box(Modifier.size(20.dp).testTag("all").triStateToggleable(state) { state = ToggleableState.On }) }
        onNodeWithTag("all").assertIsOff()
        onNodeWithTag("all").performClick()
        onNodeWithTag("all").assertIsOn()
    }

    @Test
    fun aMergedRowReadsAsOneName() = runRavenTest {
        var status by mutableStateOf("Connected")
        setContent {
            Row(Modifier.testTag("row").semantics(mergeDescendants = true) {}) {
                Text("Wi-Fi", Modifier.testTag("title"))
                Text(status, Modifier.testTag("status"))
            }
        }
        waitForIdle()
        val row = onNodeWithTag("row").fetchWidget()
        assertEquals("Wi-Fi, Connected", Rwidget_get_accessible_name(row)?.toKString())
        assertFalse(readable(onNodeWithTag("title").fetchWidget()), "its descendants are skipped")
        status = "Off"
        waitForIdle()
        frame()
        assertEquals("Wi-Fi, Off", Rwidget_get_accessible_name(row)?.toKString(), "following its descendants")
    }

    @Test
    fun clearAndSetLeavesOnlyWhatIsSet() = runRavenTest {
        var cleared by mutableStateOf(true)
        setContent {
            Box(Modifier.testTag("box").then(if (cleared) Modifier.clearAndSetSemantics { contentDescription = "Play" } else Modifier)) {
                Text("triangle", Modifier.testTag("inner"))
            }
        }
        waitForIdle()
        assertEquals("Play", Rwidget_get_accessible_name(onNodeWithTag("box").fetchWidget())?.toKString())
        assertFalse(readable(onNodeWithTag("inner").fetchWidget()))
        cleared = false
        waitForIdle()
        assertTrue(readable(onNodeWithTag("inner").fetchWidget()), "shown again once the clearing goes")
    }
}
