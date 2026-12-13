package raven.compose.ui

import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_A
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_TEXT_INPUT
import raven.cinterop.Rid
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.ui.input.key.KeyEventType
import raven.compose.ui.input.key.onPreviewKeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals

/** Window(onPreviewKeyEvent): every key of the window first, before the focused path's previews. */
class WindowPreviewKeyTest {
    private val Field = WidgetDescriptor("Field", R_WIDGET_TEXT_INPUT)

    @Test
    fun theWindowsPreviewComesFirstAndCanConsume() {
        val seen = mutableListOf<String>()
        var consume = false
        var field: Rid? = null
        withHost({
            Window(onCloseRequest = {}, onPreviewKeyEvent = { if (it.type == KeyEventType.KeyDown) seen += "window"; consume && it.type == KeyEventType.KeyDown }) {
                RavenWidget(Field, Modifier.onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown) seen += "field"; false }, { set(Unit) { field = this.widget } })
            }
        }) {
            Rwidget_focus(field!!)
            val window = Rwidget_get_window(field!!)
            Rwindow_inject_key(window, R_KEY_A, R_TRUE, 0u)
            Rwindow_inject_key(window, R_KEY_A, R_FALSE, 0u)
            runUntilIdle()
            assertEquals(listOf("window", "field"), seen)
            seen.clear()
            consume = true
            Rwindow_inject_key(window, R_KEY_A, R_TRUE, 0u)
            Rwindow_inject_key(window, R_KEY_A, R_FALSE, 0u)
            runUntilIdle()
            assertEquals(listOf("window"), seen, "consumed: the field's preview never ran")
        }
    }
}
