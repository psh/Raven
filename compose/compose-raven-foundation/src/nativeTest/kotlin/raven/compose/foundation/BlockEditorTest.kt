package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_MOUSE_RIGHT
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.RMouseButton
import raven.cinterop.Rblock_editor_get_position
import raven.cinterop.Rblock_editor_get_script
import raven.cinterop.Rblock_editor_get_script_count
import raven.cinterop.Rblock_editor_get_slot_count
import raven.cinterop.Rblock_editor_save
import raven.cinterop.Rid
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** BlockEditor over Raven's block editor, its program controlled as text, and BlockEditorState. */
class BlockEditorTest {
    private val kinds = listOf(
        BlockKind("start", "when started", BlockShape.Hat, "Events"),
        BlockKind("move", "move %n{10}", category = "Motion"),
        BlockKind("repeat", "repeat %n{4}", BlockShape.C, "Control"),
        BlockKind("turn", "turn %m", category = "Motion", slotOptions = mapOf(0 to listOf("left", "right"))),
        BlockKind("plus", "%n + %n", BlockShape.Reporter, "Operators"),
    )

    /**
     * A program in Raven's saved form: "when started; repeat 3 { move (2 + 5); turn right }" at
     * 40, 40, and a lone "move 99" at 40, 300.
     */
    private fun program(): String = """
        (script 40 40
          (block "start" ())
          (block "repeat" ("3")
            (body 0
              (block "move" ("10")
                (in 0
                  (block "plus" ("2" "5"))))
              (block "turn" ("right")))))
        (script 40 300
          (block "move" ("99")))
    """.trimIndent() + "\n"

    private fun RavenTestScope.editor(): Rid = onNodeWithTag("blocks").fetchWidget()

    /** A click a little inside [block]'s top left corner; the palette is hidden, so the canvas starts at the widget's left. */
    private fun RavenTestScope.click(editor: Rid, block: Int, button: RMouseButton = R_MOUSE_LEFT, state: BlockEditorState) {
        val at = memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            Rblock_editor_get_position(editor, block, x.ptr, y.ptr)
            Offset(x.value, y.value)
        }
        val view = state.view()
        val rect = widgetRect(editor)
        val window = Rwidget_get_window(editor)
        Rwindow_inject_mouse_move(window, rect.x + (at.x - view.origin.x + 12f) * view.zoom, rect.y + (at.y - view.origin.y + 8f) * view.zoom)
        Rwindow_inject_mouse_button(window, button, R_TRUE)
        Rwindow_inject_mouse_button(window, button, R_FALSE)
        waitForIdle()
    }

    @Test
    fun aProgramIsLoadedAndReadBackAsATree() = runRavenTest {
        val text = program()
        val state = BlockEditorState()
        setContent { BlockEditor(text, {}, kinds, Modifier.size(800.dp, 500.dp).testTag("blocks"), state = state) }
        val editor = editor()
        assertTrue("\"99\"" in Rblock_editor_save(editor).toRavenString(), "loaded")
        val scripts = state.scripts()
        assertEquals(2, scripts.size)
        val start = scripts.first { it.kind == "start" }
        val repeat = start.next!!
        assertEquals("repeat", repeat.kind)
        assertEquals(listOf("3"), repeat.values)
        val move = repeat.bodies.single()!!
        assertEquals("move", move.kind)
        val plus = move.inputs.single()!!
        assertEquals(listOf("2", "5"), plus.values)
        assertEquals("turn", move.next!!.kind)
        assertEquals(listOf("right"), move.next!!.values)
        assertNull(move.next!!.next)
        assertEquals(listOf("99"), scripts.first { it.kind == "move" }.values)
    }

    @Test
    fun aUsersChangeIsReportedAndARefusedOneLoadedBack() = runRavenTest {
        var text by mutableStateOf(program())
        var take = false
        val reported = mutableListOf<String>()
        val state = BlockEditorState()
        setContent {
            BlockEditor(text, { reported += it; if (take) text = it }, kinds, Modifier.size(800.dp, 500.dp).testTag("blocks"), state = state, palette = false)
        }
        val editor = editor()
        frame()
        val lone = state.scripts().first { it.kind == "move" }
        state.select(lone.id)
        Rwidget_focus(editor)
        pressKey(Key.Delete)
        waitForIdle()
        frame()
        assertEquals(1, reported.size)
        assertTrue("99" !in reported.single(), "the new program, without the deleted block: ${reported.single()}")
        assertEquals(2, Rblock_editor_get_script_count(editor), "refused, the program is loaded back")

        take = true
        state.select(state.scripts().first { it.kind == "move" }.id)
        Rwidget_focus(editor)
        pressKey(Key.Delete)
        waitForIdle()
        frame()
        assertEquals(text, reported.last())
        assertEquals(1, Rblock_editor_get_script_count(editor))

        // The app's own program.
        text = program()
        waitForIdle()
        assertEquals(2, Rblock_editor_get_script_count(editor))
    }

    @Test
    fun kindsAreAddedRelabelledAndTheEventsReported() = runRavenTest {
        var kindList by mutableStateOf(kinds)
        val clicked = mutableListOf<Int>()
        val menus = mutableListOf<Int?>()
        val state = BlockEditorState()
        setContent {
            BlockEditor(
                program(), {}, kindList, Modifier.size(800.dp, 500.dp).testTag("blocks"), state = state, palette = false,
                onScriptClick = { clicked += it }, onContextMenu = { block, _ -> menus += block },
            )
        }
        val editor = editor()
        frame()
        val lone = state.scripts().first { it.kind == "move" }
        assertEquals(1, Rblock_editor_get_slot_count(editor, lone.id))
        kindList = kinds.map { if (it.name == "move") it.copy(label = "move %n{10} by %n{1}") else it } + BlockKind("stop", "stop", BlockShape.Cap, "Control")
        waitForIdle()
        assertEquals(2, Rblock_editor_get_slot_count(editor, lone.id), "relabelled in place")
        assertEquals(listOf("99", "1"), state.scripts().first { it.kind == "move" }.values, "keeping its value")

        click(editor, lone.id, state = state)
        assertEquals(listOf(lone.id), clicked)
        click(editor, lone.id, R_MOUSE_RIGHT, state)
        assertEquals(listOf<Int?>(lone.id), menus)

        // Glow and the view reach Raven.
        state.glow(lone.id, true)
        state.setView(-20f, -10f, 1.5f)
        assertEquals(BlockEditorView(Offset(-20f, -10f), 1.5f), state.view())
        assertNotEquals(0, Rblock_editor_get_script(editor, 0))
    }

    @Test
    fun anUndeletableBlockStays() = runRavenTest {
        var text by mutableStateOf(program())
        val state = BlockEditorState()
        var undeletable by mutableStateOf(setOf<Int>())
        setContent {
            BlockEditor(text, { text = it }, kinds, Modifier.size(800.dp, 500.dp).testTag("blocks"), state = state, palette = false, undeletable = undeletable)
        }
        val editor = editor()
        frame()
        val lone = state.scripts().first { it.kind == "move" }
        undeletable = setOf(lone.id)
        waitForIdle()
        state.select(lone.id)
        Rwidget_focus(editor)
        pressKey(Key.Delete)
        waitForIdle()
        frame()
        assertEquals(2, Rblock_editor_get_script_count(editor), "the block stays")
        // deletable again once it is taken out of the set
        undeletable = emptySet()
        waitForIdle()
        state.select(lone.id)
        Rwidget_focus(editor)
        pressKey(Key.Delete)
        waitForIdle()
        frame()
        assertEquals(1, Rblock_editor_get_script_count(editor))
    }
}
