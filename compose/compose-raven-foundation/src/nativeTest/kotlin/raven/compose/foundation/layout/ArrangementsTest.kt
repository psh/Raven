package raven.compose.foundation.layout

import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rwidget_get_rect
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Compose's arrangements, FlowRow's lines, fractions, `weight(fill = false)` and `matchParentSize`,
 * read back from Raven's layout (spec section 6, Layout, arrangements and sizes).
 */
class ArrangementsTest {
    /** The left edge and width of [tag], relative to the widget tagged "parent". */
    private fun RavenTestScope.rect(tag: String): List<Float> = memScoped {
        fun read(t: String): List<Float> {
            val values = List(4) { alloc<FloatVar>() }
            Rwidget_get_rect(onNodeWithTag(t).fetchWidget(), values[0].ptr, values[1].ptr, values[2].ptr, values[3].ptr)
            return values.map { it.value }
        }
        val parent = read("parent")
        val r = read(tag)
        listOf(r[0] - parent[0], r[1] - parent[1], r[2], r[3])
    }

    private fun RavenTestScope.row(arrangement: Arrangement.Horizontal, rtl: Boolean = false, weighted: Boolean = false) = setContent {
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Row(Modifier.size(400.dp, 50.dp).testTag("parent"), horizontalArrangement = arrangement) {
                Box(Modifier.size(50.dp).testTag("a"))
                Box((if (weighted) Modifier.weight(1f) else Modifier.size(50.dp)).height(50.dp).testTag("b"))
                Box(Modifier.size(50.dp).testTag("c"))
            }
        }
    }

    private fun RavenTestScope.lefts(): List<Float> = listOf("a", "b", "c").map { rect(it)[0] }

    @Test
    fun eachArrangementPlacesWhatTheChildrenLeave() {
        // 150 of 400: 250 left
        val expected = mapOf(
            Arrangement.Start to listOf(0f, 50f, 100f),
            Arrangement.Center to listOf(125f, 175f, 225f),
            Arrangement.End to listOf(250f, 300f, 350f),
            Arrangement.SpaceBetween to listOf(0f, 175f, 350f),
            Arrangement.SpaceEvenly to listOf(62.5f, 175f, 287.5f),
            Arrangement.spacedBy(10.dp) to listOf(0f, 60f, 120f),
            Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally) to listOf(115f, 175f, 235f),
            Arrangement.spacedBy(10.dp, Alignment.End) to listOf(230f, 290f, 350f),
        )
        for ((arrangement, lefts) in expected) {
            runRavenTest {
                row(arrangement)
                assertEquals(lefts, lefts(), "$arrangement")
            }
        }
        runRavenTest {
            row(Arrangement.SpaceAround)
            val l = lefts()
            assertEquals(250f / 6, l[0], 0.5f)
            assertEquals(175f, l[1], 0.5f)
        }
    }

    @Test
    fun aWeightedChildLeavesNothingToArrange() = runRavenTest {
        row(Arrangement.SpaceEvenly, weighted = true)
        assertEquals(listOf(0f, 50f, 350f), lefts())
        assertEquals(300f, rect("b")[2])
    }

    @Test
    fun startAndEndFollowRightToLeft() = runRavenTest {
        row(Arrangement.End, rtl = true)
        assertEquals(listOf(100f, 50f, 0f), lefts())
    }

    @Test
    fun aColumnArrangesDown() = runRavenTest {
        setContent {
            Column(Modifier.size(100.dp, 300.dp).testTag("parent"), verticalArrangement = Arrangement.Bottom) {
                Box(Modifier.size(50.dp).testTag("a"))
                Box(Modifier.size(50.dp).testTag("b"))
            }
        }
        assertEquals(200f, rect("a")[1])
        assertEquals(250f, rect("b")[1])
    }

    @Test
    fun aShortScrollingColumnIsArrangedInItsView() = runRavenTest {
        setContent {
            VerticalScroll(Modifier.size(100.dp, 300.dp).testTag("parent"), verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(50.dp, 100.dp).testTag("a"))
            }
        }
        assertEquals(100f, rect("a")[1])
    }

    @Test
    fun aFlowRowSpacesAndAlignsItsLines() = runRavenTest {
        setContent {
            FlowRow(
                Modifier.width(100.dp).testTag("parent"),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp, 20.dp).testTag("a"))
                Box(Modifier.size(40.dp, 30.dp).testTag("b"))
                Box(Modifier.size(40.dp, 20.dp).testTag("c"))
            }
        }
        // the first line: 88 wide, centred in 100; a centred in the line's 30
        assertEquals(listOf(6f, 5f, 40f, 20f), rect("a"))
        assertEquals(listOf(54f, 0f, 40f, 30f), rect("b"))
        // the second, 6 below, centred alone
        assertEquals(listOf(30f, 36f, 40f, 20f), rect("c"))
    }

    @Test
    fun aFractionIsThatShareOfTheParent() = runRavenTest {
        setContent {
            Column(Modifier.size(400.dp, 300.dp).testTag("parent"), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth(0.5f).height(10.dp).testTag("across"))
                Box(Modifier.fillMaxHeight(0.25f).width(10.dp).testTag("along"))
                Box(Modifier.fillMaxWidth().height(10.dp).testTag("whole"))
            }
        }
        assertEquals(listOf(100f, 0f, 200f, 10f), rect("across"))
        assertEquals(listOf(195f, 10f, 10f, 75f), rect("along"))
        assertEquals(listOf(0f, 85f, 400f, 10f), rect("whole"))
    }

    @Test
    fun aFractionInABox() = runRavenTest {
        setContent {
            Box(Modifier.size(400.dp, 200.dp).testTag("parent"), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize(0.5f).testTag("half"))
            }
        }
        assertEquals(listOf(100f, 50f, 200f, 100f), rect("half"))
    }

    @Test
    fun aLooseWeightTakesItsOwnSizeWhenSmaller() = runRavenTest {
        setContent {
            Row(Modifier.size(400.dp, 50.dp).testTag("parent"), horizontalArrangement = Arrangement.End) {
                Box(Modifier.width(60.dp).weight(1f, fill = false).height(10.dp).testTag("loose"))
                Box(Modifier.size(40.dp).testTag("other"))
            }
        }
        assertEquals(listOf(300f, 0f, 60f, 10f), rect("loose"))
        assertEquals(360f, rect("other")[0])
    }

    @Test
    fun matchParentSizeFillsTheBoxWithoutGrowingIt() = runRavenTest {
        setContent {
            Row {
                Box(Modifier.testTag("parent")) {
                    Box(Modifier.matchParentSize().testTag("behind"))
                    Box(Modifier.size(80.dp, 30.dp))
                    Box(Modifier.size(300.dp).matchParentSize().testTag("large"))
                }
            }
        }
        assertEquals(listOf(0f, 0f, 80f, 30f), rect("behind"))
        assertEquals(listOf(0f, 0f, 80f, 30f), rect("large"))
    }
}
