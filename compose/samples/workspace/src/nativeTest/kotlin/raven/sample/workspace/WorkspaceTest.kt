@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.workspace

import raven.compose.ui.test.rightClick
import raven.compose.ui.test.click
import raven.compose.ui.geometry.Offset
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOD_SHIFT
import raven.cinterop.R_KEY_LEFT_SHIFT
import raven.cinterop.Rwindow_inject_key
import raven.cinterop.Rwindow_inject_text
import raven.cinterop.Rtable_get_cell
import raven.cinterop.Rtable_is_editing
import raven.cinterop.Rtable_edit_cell
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_get_remember
import raven.cinterop.Rtheme_get_metric
import raven.cinterop.R_METRIC_ROW_HEIGHT
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rmdir
import raven.cinterop.R_TRUE
import raven.cinterop.Rcombo_box_get_selected
import raven.cinterop.Rdock_area_hide_panel
import raven.cinterop.Rdock_area_is_panel_shown
import raven.cinterop.Rfile_browser_select
import raven.cinterop.Rtext_editor_get_text
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_parent
import raven.compose.foundation.DockAreaState
import raven.compose.foundation.rememberDockAreaState
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The workspace sample, headless. */
class WorkspaceTest {
    private val workspace = Workspace()
    private lateinit var dock: DockAreaState
    private val directory = memScoped { checkNotNull(mkdtemp("/tmp/compose-raven-workspace-XXXXXX".cstr.getPointer(this))).toKString() }

    private fun RavenTestScope.show() {
        setApplicationContent { WorkspaceApp(onCloseRequest = {}, workspace = workspace, dock = rememberDockAreaState().also { dock = it }, directory = directory) }
        waitForIdle()
    }

    private fun RavenTestScope.panelOf(tag: String) = Rwidget_get_parent(onNodeWithTag(tag).fetchWidget())

    @Test
    fun aNewNoteIsAPanelInFront() = runRavenTest {
        show()
        onNodeWithTag("note").performClick()
        waitForIdle()
        assertEquals(listOf("Note 1"), workspace.editors.map { it.title })
        val dockWidget = onNodeWithTag("dock").fetchWidget()
        assertEquals(R_TRUE, Rdock_area_is_panel_shown(dockWidget, panelOf("panel1")), "brought forward")
        assertEquals("New panel: Note 1", workspace.log.last())
        assertEquals("New panel", workspace.islandTitle)
        assertTrue(workspace.islandExpanded, "the island tells it")
        assertTrue("panel1" in dock.layout, dock.layout)
    }

    @Test
    fun theWindowIsRemembered() = runRavenTest {
        show()
        val window = Rwidget_get_window(onNodeWithTag("dock").fetchWidget())
        assertEquals("main", Rwindow_get_remember(window)?.toKString())
    }

    @Test
    fun aLayoutIsSavedAndRestored() = runRavenTest {
        show()
        onNodeWithTag("restore").performClick()
        waitForIdle()
        assertEquals("Nothing saved yet: Use \"Save layout\" first.", workspace.log.last())

        onNodeWithTag("save").performClick()
        waitForIdle()
        val saved = dock.layout
        assertEquals("Layout saved: $saved", workspace.log.last())

        // The user hides the log: the layout shown follows.
        Rdock_area_hide_panel(onNodeWithTag("dock").fetchWidget(), panelOf("log"))
        waitForIdle()
        assertNotEquals(saved, dock.layout)
        onNodeWithTag("layout").assertExists()

        onNodeWithTag("restore").performClick()
        waitForIdle()
        assertEquals(saved, dock.layout)
        assertEquals("Layout restored: The panels fly back to where they were.", workspace.log.last())
    }

    @Test
    fun aFileAcceptedOpensInANewPanel() = runRavenTest {
        val path = "$directory/notes.c"
        val file = fopen(path, "w")
        fputs("int x;\n", file)
        fclose(file)
        try {
            show()
            val browser = onNodeWithTag("files").fetchWidget()
            Rfile_browser_select(browser, "notes.c")
            Rwidget_focus(browser)
            pressKey(Key.Enter)
            waitForIdle()
            assertEquals(listOf("notes.c"), workspace.editors.map { it.title })
            assertEquals("C", workspace.editors.single().language)
            assertEquals("int x;\n", Rtext_editor_get_text(onNodeWithTag("panel1").fetchWidget()).toRavenString())
            assertEquals("Opened: notes.c", workspace.log.last())
        } finally {
            remove(path)
            rmdir(directory)
        }
    }

    @Test
    fun theThemeStartsTheMaterialOver() = runRavenTest {
        show()
        onNodeWithTag("material").performSelection(3)
        waitForIdle()
        assertEquals("Material of everything: Frosted glass", workspace.log.last())
        onNodeWithTag("theme").performSelection(0)
        waitForIdle()
        assertEquals("Theme: Dark", workspace.log.last())
        assertEquals(0, Rcombo_box_get_selected(onNodeWithTag("material").fetchWidget()), "as the theme again")
    }

    /** The Tasks panel in front, and the middle of [row] in its table at [x]. */
    private fun RavenTestScope.showTasks() {
        show()
        dock.showPanel("tasks")
        waitForIdle()
    }

    private fun rowPoint(row: Int, x: Float = 60f): Offset {
        val rowHeight = Rtheme_get_metric(R_METRIC_ROW_HEIGHT)
        return Offset(x, 1f + rowHeight + 4f + rowHeight * row + rowHeight / 2)
    }

    @Test
    fun anEstimateIsCheckedAsANumberOfHours() = runRavenTest {
        showTasks()
        val table = onNodeWithTag("tasks").fetchWidget()
        val window = Rwidget_get_window(table)
        assertEquals(R_TRUE, Rtable_edit_cell(table, 0, 5))
        Rwindow_inject_text(window, "soon")
        pressKey(Key.Enter)
        assertEquals("Not a number of hours: soon", workspace.log.last())
        assertEquals(R_TRUE, Rtable_is_editing(table), "the editor stays open on the text")
        pressKey(Key.Escape)
        assertEquals(R_TRUE, Rtable_edit_cell(table, 0, 5))
        Rwindow_inject_text(window, "4.5")
        pressKey(Key.Enter)
        assertEquals("4.50", workspace.tasks.tasks[0].estimate)
        assertEquals("Task edited: Dock layout, Estimate (h): 4.5", workspace.log.last())
        waitForIdle()
        assertEquals("4.50", Rtable_get_cell(table, 0, 5).toRavenString())
    }

    @Test
    fun aTaskIsCheckedDone() = runRavenTest {
        showTasks()
        // Done is the column after the frozen Task, 170 wide.
        onNodeWithTag("tasks").performMouseInput { click(rowPoint(1, x = 1f + 170f + 28f)) }
        waitForIdle()
        val task = workspace.tasks.tasks[1]
        assertTrue(task.done)
        assertEquals("Done", task.status)
        assertEquals("1", task.progress)
        assertEquals("Task done: Table editing", workspace.log.last())
    }

    @Test
    fun selectedTasksAreAssignedByTheBoxAndTheMenu() = runRavenTest {
        showTasks()
        onNodeWithTag("tasks").performMouseInput { click(rowPoint(2)) }
        val table = onNodeWithTag("tasks").fetchWidget()
        val window = Rwidget_get_window(table)
        Rwindow_inject_key(window, R_KEY_LEFT_SHIFT, R_TRUE, R_MOD_SHIFT)
        onNodeWithTag("tasks").performMouseInput { click(rowPoint(3)) }
        Rwindow_inject_key(window, R_KEY_LEFT_SHIFT, R_FALSE, 0u)
        waitForIdle()
        assertEquals(setOf(2, 3), workspace.tasks.selection)
        onNodeWithTag("assignee").performSelection(4)
        waitForIdle()
        assertEquals(listOf("Björn Ångström", "Björn Ångström"), workspace.tasks.tasks.slice(2..3).map { it.owner })
        assertEquals("Assigned: 2 tasks to Björn Ångström", workspace.log.last())

        // The menu, on a task outside the selection: that task alone.
        onNodeWithTag("tasks").performMouseInput { rightClick(rowPoint(6)) }
        clickOpenMenuItem("Assign to Søren Holm")
        waitForIdle()
        assertEquals(setOf(6), workspace.tasks.selection)
        assertEquals("Søren Holm", workspace.tasks.tasks[6].owner)
        assertEquals("Assigned: 1 task to Søren Holm", workspace.log.last())
    }
}
