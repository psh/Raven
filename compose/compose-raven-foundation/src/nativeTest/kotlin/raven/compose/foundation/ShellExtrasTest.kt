package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rmdir
import platform.posix.usleep
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Risland_is_expanded
import raven.cinterop.Rquit
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.ApplicationScope
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.res.painterResource
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The shell's details (0423): the header bar's title and buttons, the tray's title, the jump list, an island unfolded for a while, a file browser's folder. */
class ShellExtrasTest {
    private class RecordingHeaderBar : HeaderBarCalls() {
        val calls = mutableListOf<String>()

        override fun setButtonSide(bar: Rid, side: WindowButtonSide) {
            calls += "side $side"
            super.setButtonSide(bar, side)
        }

        override fun setTitleAlignment(bar: Rid, alignment: HeaderTitleAlignment) {
            calls += "title $alignment"
            super.setTitleAlignment(bar, alignment)
        }

        override fun setTitleNotch(bar: Rid, notch: Boolean) {
            calls += "notch $notch"
            super.setTitleNotch(bar, notch)
        }
    }

    private class RecordingShell : ShellCalls() {
        val calls = mutableListOf<String>()
        var jumpListTaken: Boolean? = null

        override fun setTrayTitle(tray: Rid, title: String?) {
            calls += "title $title"
            super.setTrayTitle(tray, title)
        }

        override fun setJumpList(tasks: List<JumpTask>): Boolean {
            calls += "jump list ${tasks.map { it.title }}"
            return super.setJumpList(tasks).also { jumpListTaken = it }
        }
    }

    private object App : ApplicationScope {
        override fun exitApplication() = Rquit(0)
    }

    @AfterTest
    fun restore() {
        headerBarCalls = HeaderBarCalls()
        shellCalls = ShellCalls()
    }

    @Test
    fun theHeaderBarsTitleAndButtonsReachRaven() = runRavenTest {
        val calls = RecordingHeaderBar()
        headerBarCalls = calls
        var alignment by mutableStateOf(HeaderTitleAlignment.Start)
        var notch by mutableStateOf(true)
        var side by mutableStateOf<WindowButtonSide?>(WindowButtonSide.Right)
        host.start {
            Window(onCloseRequest = {}, title = "Test", customHeader = true) {
                HeaderBar(titleAlignment = alignment, titleNotch = notch, buttonSide = side)
            }
        }
        waitForIdle()
        assertEquals(listOf("title Start", "notch true", "side Right"), calls.calls)
        calls.calls.clear()
        alignment = HeaderTitleAlignment.Center
        notch = false
        side = null
        waitForIdle()
        assertEquals(listOf("title Center", "notch false", "side ${WindowButtonSide.Left}"), calls.calls, "null is macOS's side here")
    }

    @Test
    fun theTraysTitleIsSentOnlyWhenItChanges() = runRavenTest {
        val calls = RecordingShell()
        shellCalls = calls
        var title by mutableStateOf<String?>(null)
        setApplicationContent { with(App) { Tray(painterResource("$TEST_RESOURCES/tray.png"), title = title) } }
        assertEquals(emptyList(), calls.calls, "no title: Raven's default")
        title = "3:42"
        waitForIdle()
        title = ""
        waitForIdle()
        assertEquals(listOf("title 3:42", "title null"), calls.calls, "empty is none")
    }

    @Test
    fun theLastJumpListComposedIsTheTaskbars() = runRavenTest {
        val calls = RecordingShell()
        shellCalls = calls
        var second by mutableStateOf(true)
        var tasks by mutableStateOf(listOf(JumpTask("New window", "--new-window")))
        setApplicationContent {
            with(App) {
                JumpList(tasks)
                if (second) JumpList(listOf(JumpTask("Private window", "--private", "No history")))
            }
        }
        assertEquals(listOf("jump list [New window]", "jump list [Private window]"), calls.calls)
        assertEquals(true, calls.jumpListTaken, "headless Raven takes one, as Windows does")
        calls.calls.clear()
        second = false
        waitForIdle()
        tasks = emptyList()
        waitForIdle()
        assertEquals(listOf("jump list [New window]", "jump list []"), calls.calls)
        assertFailsWith<IllegalArgumentException> { JumpTask("", "--new") }
    }

    @Test
    fun anIslandUnfoldsForAWhileAndFoldsBack() = runRavenTest {
        val changes = mutableListOf<Boolean>()
        val controller = IslandController()
        setContent {
            Island(
                expanded = false, onExpandedChange = { changes += it }, Modifier.testTag("island"), controller = controller,
                folded = { Text("Now") }, unfolded = { Text("Playing") },
            )
        }
        val island = onNodeWithTag("island").fetchWidget()
        controller.expandFor(0.2.seconds)
        waitForIdle()
        assertEquals(R_TRUE, Risland_is_expanded(island), "unfolded, though expanded is false")
        assertEquals(emptyList(), changes, "and the app isn't asked")
        // Raven's timer runs on the real clock.
        repeat(200) {
            if (Risland_is_expanded(island) != R_TRUE) return@repeat
            usleep(10_000u)
            mainClock.advanceTimeByFrame()
        }
        waitForIdle()
        assertFalse(Risland_is_expanded(island) == R_TRUE, "folded back")
        assertEquals(listOf(false), changes)
        assertFailsWith<IllegalArgumentException> { controller.expandFor((-1).seconds) }
        IslandController().expandFor(Duration.ZERO) // no island: nothing
    }

    @Test
    fun aFileBrowsersFolderIsReadAgainAndSelectedIn() = runRavenTest {
        val directory = memScoped { checkNotNull(mkdtemp("/tmp/compose-raven-browser-XXXXXX".cstr.getPointer(this))).toKString() }
        val state = FileBrowserState()
        val selected = mutableListOf<List<String>>()
        try {
            setContent {
                FileBrowser(Modifier.testTag("browser").fillMaxSize(), initialDirectory = directory, state = state, onSelectionChange = { selected += it })
            }
            assertTrue(state.directory.trimEnd('/').endsWith(directory.substringAfterLast('/')), state.directory)
            fclose(fopen("$directory/saved.txt", "w"))
            assertFalse(state.select("saved.txt"), "not read yet")
            state.refresh()
            assertTrue(state.select("saved.txt"))
            waitForIdle()
            assertEquals(listOf("saved.txt"), selected.last().map { it.substringAfterLast('/') })
            assertFalse(state.select("nothing.txt"))
        } finally {
            remove("$directory/saved.txt")
            rmdir(directory)
        }
        assertFalse(FileBrowserState().select("saved.txt"), "no browser: nothing")
    }
}
