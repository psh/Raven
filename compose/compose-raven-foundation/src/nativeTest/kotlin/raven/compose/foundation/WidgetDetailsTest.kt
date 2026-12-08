@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import raven.cinterop.R_TRUE
import raven.cinterop.Rcarousel_get_page
import raven.cinterop.Rcombo_box_get_text
import raven.cinterop.Rcombo_box_is_editable
import raven.cinterop.Rid
import raven.cinterop.Rspin_box_get_buttons
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_invalidate
import raven.cinterop.Rwindow_inject_text
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.foundation.pager.HorizontalPager
import raven.compose.foundation.pager.PagerState
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.math.abs
import raven.compose.ui.geometry.Size
import raven.compose.foundation.layout.HorizontalSplitter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 0416's smaller details: Plot's conversions and axes, the editable ComboBox, SpinBox buttons, the pager's steps, menus, item colours. */
class WidgetDetailsTest {
    @Test
    fun aPlotConvertsBetweenItsDataAndItsPoints() = runRavenTest {
        val state = PlotState()
        assertNull(state.dataToPoint(1.0, 1.0), "not shown yet")
        var yVisible by mutableStateOf<Boolean?>(null)
        setContent {
            Plot(
                Modifier.size(400.dp, 300.dp).testTag("plot"), state = state,
                xAxis = PlotAxis(range = 0.0..10.0), yAxis = PlotAxis(range = 0.0..10.0, visible = yVisible),
            ) { series("s", doubleArrayOf(0.0, 10.0), x = doubleArrayOf(0.0, 10.0)) }
        }
        val point = assertNotNull(state.dataToPoint(5.0, 5.0))
        val (x, y) = assertNotNull(state.pointToData(point))
        assertTrue(abs(x - 5.0) < 1e-6 && abs(y - 5.0) < 1e-6, "back again: $x, $y")
        // a higher value is higher up
        assertTrue(assertNotNull(state.dataToPoint(5.0, 8.0)).y < point.y)
        // the Y axis hidden gives its room to the data: the middle moves left
        yVisible = false
        waitForIdle()
        assertTrue(assertNotNull(state.dataToPoint(5.0, 5.0)).x < point.x)
    }

    @Test
    fun anEditableComboBoxReportsWhatIsTypedAndWhatIsChosenOnce() = runRavenTest {
        var text by mutableStateOf("")
        val reported = mutableListOf<String>()
        val state = ComboBoxState()
        setContent {
            ComboBox(listOf("Apple", "Pear"), text, { reported += it; text = it }, Modifier.testTag("combo"), state = state)
        }
        val combo = onNodeWithTag("combo").fetchWidget()
        assertEquals(R_TRUE, Rcombo_box_is_editable(combo))
        onNodeWithTag("combo").performClick()
        Rwindow_inject_text(Rwidget_get_window(combo), "Kiw")
        waitForIdle()
        assertEquals(listOf("K", "Ki", "Kiw"), reported)
        // typing an item's text: reported once, though Raven also selects the item
        reported.clear()
        repeat(3) { pressKey(Key.Backspace) }
        Rwindow_inject_text(Rwidget_get_window(combo), "Pear")
        waitForIdle()
        assertEquals("Pear", reported.last())
        assertEquals(1, reported.count { it == "Pear" })
        // the app's text wins
        text = "Plum"
        waitForIdle()
        assertEquals("Plum", Rcombo_box_get_text(combo).toRavenString())
        // the state opens and closes the list
        state.open()
        waitForIdle()
        assertTrue(state.isOpen)
        state.close()
        waitForIdle()
        assertFalse(state.isOpen)
    }

    @Test
    fun aSpinBoxShowsItsButtonsWhenAsked() = runRavenTest {
        var buttons by mutableStateOf(true)
        setContent { SpinBox(3, {}, Modifier.testTag("spin"), showButtons = buttons) }
        assertEquals(R_TRUE, Rspin_box_get_buttons(onNodeWithTag("spin").fetchWidget()))
        buttons = false
        waitForIdle()
        assertEquals(0, Rspin_box_get_buttons(onNodeWithTag("spin").fetchWidget()))
    }

    @Test
    fun thePagerStepsToTheNextPageAndRoundALoop() = runRavenTest {
        val state = PagerState { 3 }
        lateinit var scope: CoroutineScope
        setContent {
            scope = rememberCoroutineScope()
            HorizontalPager(state, Modifier.size(400.dp, 300.dp).testTag("pager"), loop = true) { Text("page $it") }
        }
        val pager = onNodeWithTag("pager").fetchWidget()
        fun step(forward: Boolean) {
            scope.launch { if (forward) state.animateScrollToNextPage() else state.animateScrollToPreviousPage() }
            waitForIdle()
        }
        step(forward = true)
        assertEquals(1, state.currentPage)
        assertEquals(1, Rcarousel_get_page(pager))
        step(forward = false)
        step(forward = false)
        assertEquals(2, state.currentPage, "the first page's previous is the last, in a loop")
    }

    @Test
    fun menusShowAShortcutTextAndATitleColour() {
        val texts = mutableListOf<String?>()
        val colours = mutableListOf<Color>()
        val previous = menuCalls
        menuCalls = object : MenuCalls() {
            override fun setShortcutText(item: Rid, text: String?) {
                texts += text
                super.setShortcutText(item, text)
            }

            override fun setTitleColor(menu: Rid, color: Color) {
                colours += color
                super.setTitleColor(menu, color)
            }
        }
        try {
            runRavenTest {
                var hint by mutableStateOf<String?>("Space")
                setContent {
                    MenuBar {
                        Menu("Play", titleColor = Color.Red) {
                            Item("Pause", onClick = {}, shortcutText = hint)
                        }
                    }
                }
                hint = null
                waitForIdle()
                assertEquals(listOf("Space", null), texts)
                assertTrue(Color.Red in colours)
            }
        } finally {
            menuCalls = previous
        }
    }

    @Test
    fun listAndTreeItemsHaveTheirColours() {
        val treeColours = mutableListOf<Color>()
        val previous = treeCalls
        treeCalls = object : TreeCalls() {
            override fun setTextColor(item: Rid, color: Color) {
                treeColours += color
                super.setTextColor(item, color)
            }
        }
        try {
            runRavenTest {
                val asked = mutableSetOf<Int>()
                var warn by mutableStateOf(true)
                setContent {
                    // read as it composes: a change recomposes the tree, which asks for the colours again
                    val warning = warn
                    Column {
                        ListView(
                            listOf("ok", "late", "ok"), { it }, -1, {}, Modifier.size(200.dp, 100.dp).testTag("list"),
                            itemColor = { item: String -> asked += 1; if (item == "late") Color.Red else null },
                        )
                        TreeView(
                            listOf("a", "b"), { emptyList() }, { it }, { it }, emptySet(), {}, emptySet(), {},
                            modifier = Modifier.size(200.dp, 100.dp),
                            itemColor = { if (warning && it == "b") Color.Red else null },
                        )
                    }
                }
                Rwidget_invalidate(onNodeWithTag("list").fetchWidget())
                waitForIdle()
                assertTrue(asked.isNotEmpty(), "the list asks for its rows' colours")
                assertEquals(listOf(Color.Red), treeColours, "only b's, the theme's being Raven's own")
                warn = false
                waitForIdle()
                assertEquals(listOf(Color.Red, Color.Unspecified), treeColours)
            }
        } finally {
            treeCalls = previous
        }
    }

    @Test
    fun graphAndTimelineStylesAreRavensAndARefusedOneIsReported() = runRavenTest {
        var nodeStyle by mutableStateOf(mapOf("HeaderStyle" to "Gradient", "Glow" to "0.5"))
        var trackStyle by mutableStateOf(mapOf("ClipStyle" to "Outline"))
        setContent {
            Column {
                NodeGraph(
                    listOf(
                        GraphNode(
                            "a", "A", Offset(10f, 10f), active = true, activeColor = Color.Red, style = nodeStyle,
                            outputs = listOf(GraphPin("out", "Out", style = mapOf("Shape" to "Diamond"))),
                        ),
                    ),
                    emptyList(), Modifier.size(300.dp, 200.dp),
                )
                Timeline(
                    listOf(
                        TimelineTrack(
                            "t", "Track", style = trackStyle,
                            items = listOf(TimelineItem.Clip("c", 1.0, 2.0, style = mapOf("Style" to "Gradient")), TimelineItem.Key("k", 4.0, style = mapOf("Shape" to "Circle"))),
                        ),
                    ),
                    Modifier.size(300.dp, 150.dp), markers = listOf(TimelineMarker("m", 5.0, style = mapOf("Glow" to "0.3"))), duration = 10.0,
                )
            }
        }
        assertEquals(emptyList(), takeRavenErrors(), "Raven took them")
        // one taken out goes back to the graph's ("" is Raven's default), one Raven doesn't know is reported
        nodeStyle = mapOf("HeaderStyle" to "Gradient", "Sparkle" to "1")
        trackStyle = emptyMap()
        waitForIdle()
        val errors = takeRavenErrors()
        assertEquals(1, errors.size, errors.toString())
        assertTrue("Sparkle" in errors.single(), errors.single())
    }

    @Test
    fun splittersColourPickersAndShadowsTakeTheirParameters() = runRavenTest {
        var previous by mutableStateOf(Color.Blue)
        setContent {
            Column {
                HorizontalSplitter(Modifier.size(300.dp, 100.dp), minPaneSize = 60.dp) {
                    Text("left")
                    Text("right")
                }
                ColorPicker(Color.Red, {}, previousColor = previous)
                Canvas(Modifier.size(50.dp, 50.dp)) {
                    drawShadow(Color.Black, Offset(4f, 4f), Size(30f, 30f), cornerRadius = 6f, blur = 10f)
                }
            }
        }
        previous = Color.Unspecified
        waitForIdle()
        assertEquals(emptyList(), takeRavenErrors())
    }
}
